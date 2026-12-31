package com.dhafer.repraid.card

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.fight.BossSprites
import com.dhafer.repraid.fight.SnoozeSlimeSprites
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.From
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.glideIn
import com.dhafer.repraid.ui.glidingBackground
import com.dhafer.repraid.ui.slash
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.RepRaidTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The victory card of a won [fight]. What the player sees here is the picture itself, only smaller. */
@Composable
fun VictoryCardScreen(hero: Hero, boss: BossSprites, fight: FinishedFight, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // Null for a short moment. The card is ready before its place has glided in.
    val card by produceState<ImageBitmap?>(initialValue = null, context, hero, boss, fight) {
        value = withContext(Dispatchers.Default) { drawVictoryCard(context, hero, boss, fight) }
    }
    val resources = LocalResources.current
    // Nobody can read a picture aloud, so this says what is on it.
    val description = resources.cardHeadline(boss, fight).replace('\n', ' ') + ". " + resources.cardScore(fight)
    val entrance = LocalEntrance.current
    val colors = LocalHeroColors.current
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .glidingBackground(entrance, colors)
            .drawBehind {
                glideIn(entrance.line(3)) { slash(colors.base, leftTop = 0.07f, leftBottom = 0.19f) }
                glideIn(entrance.line(4)) { slash(colors.base, leftTop = 0.67f, leftBottom = 0.88f) }
            },
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState()) // Only on a phone turned on its side.
                .height(maxHeight.coerceAtLeast(560.dp))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            OutlinedText(
                text = stringResource(R.string.card_title),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .glideIn(entrance, From.Left)
                    .semantics { heading() },
            )
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .glideIn(entrance, From.Right, order = 1),
            ) {
                card?.let {
                    Image(
                        bitmap = it,
                        contentDescription = description,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

private val PreviewFight = FinishedFight(
    finishedAt = 1_798_545_600_000,
    bossId = "snooze-slime",
    exercise = Exercise.Squats,
    reps = 24,
    formScore = 88,
    bestCombo = 7,
)

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun VictoryCardPreview() {
    RepRaidTheme { VictoryCardScreen(Hero.Male, SnoozeSlimeSprites, PreviewFight) }
}

@Preview(widthDp = 360, heightDp = 592, fontScale = 1.5f)
@Composable
private fun VictoryCardBigTextPreview() {
    RepRaidTheme(Hero.Female.colors) {
        VictoryCardScreen(Hero.Female, SnoozeSlimeSprites, PreviewFight.copy(exercise = Exercise.PushUps))
    }
}

@Preview(widthDp = 757, heightDp = 360)
@Composable
private fun VictoryCardOnItsSidePreview() {
    RepRaidTheme { VictoryCardScreen(Hero.Male, SnoozeSlimeSprites, PreviewFight) }
}
