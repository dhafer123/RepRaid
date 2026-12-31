package com.dhafer.repraid.bosses

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.fight.Boss
import com.dhafer.repraid.fight.SnoozeSlimeSprites
import com.dhafer.repraid.sound.withTapSound
import com.dhafer.repraid.ui.From
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.Sprite
import com.dhafer.repraid.ui.drawPixelArt
import com.dhafer.repraid.ui.glideIn
import com.dhafer.repraid.ui.glidingBackground
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.FemaleHeroColors
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Muted
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme
import com.dhafer.repraid.ui.theme.Slate
import kotlin.math.min

/** The upper edge of each band climbs this much from left to right, and has an ink line this thick. */
private val EdgeClimb = 36.dp
private val EdgeLine = 10.dp

/** All [bosses], one band each. The player chooses one of the opponents, and the button starts the fight. */
@Composable
fun BossesScreen(bosses: List<ListedBoss>, onFight: (Opponent) -> Unit, modifier: Modifier = Modifier) {
    var chosenId by rememberSaveable { mutableStateOf(bosses.opponent().id) }
    val chosen = bosses.opponent(chosenId)
    val entrance = LocalEntrance.current
    val titleColor = LocalHeroColors.current.base

    Column(
        modifier
            .fillMaxSize()
            .glidingBackground(entrance, LocalHeroColors.current),
    ) {
        // Everything but the button scrolls, because the list can get longer than the screen.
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
                    .drawBehind { glideIn(entrance.line(3)) { drawRect(titleColor) } }
                    .statusBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 52.dp)
                    .glideIn(entrance, From.Left)
                    .semantics { heading() },
            )
            Column(Modifier.selectableGroup()) {
                bosses.forEachIndexed { index, boss ->
                    when (boss) {
                        is Opponent -> OpponentBand(
                            opponent = boss,
                            isChosen = boss == chosen,
                            onClick = { chosenId = boss.id },
                            order = index,
                        )
                        is LockedBoss -> LockedBand(boss, order = index)
                    }
                }
            }
        }
        SlantedButton(
            text = stringResource(R.string.bosses_fight, stringResource(chosen.name)),
            onClick = { onFight(chosen) },
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp)
                .glideIn(entrance, From.Below, order = 2),
        )
    }
}

@Composable
private fun OpponentBand(
    opponent: Opponent,
    isChosen: Boolean,
    onClick: () -> Unit,
    /** The place in the list. The upper bands glide in first. */
    order: Int,
    modifier: Modifier = Modifier,
) {
    val entrance = LocalEntrance.current
    val color = if (isChosen) BossRed else Slate
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { climbingBand(color, entrance.line(4 + order)) }
            // Screen readers say "selected", which others see from the color.
            // No ripple, because it would be a straight box on the leaning band. The color answers the tap.
            .selectable(
                selected = isChosen,
                interactionSource = null,
                indication = null,
                role = Role.RadioButton,
                onClick = withTapSound(onClick),
            )
            .padding(start = 24.dp, end = 8.dp, bottom = 46.dp),
    ) {
        // Two lines for the name, and the rest of the width for the boss.
        Column(
            Modifier
                .width(128.dp * LocalDensity.current.fontScale)
                .glideIn(entrance, From.Left, order),
        ) {
            OutlinedText(text = stringResource(opponent.name), style = MaterialTheme.typography.headlineLarge)
            Text(
                text = stringResource(R.string.bosses_ready),
                color = Paper,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Sprite(
            animation = opponent.sprites.idle,
            modifier = Modifier
                .weight(1f)
                .height(212.dp)
                .glideIn(entrance, From.Right, order),
        )
    }
}

/** Only to look at. */
@Composable
private fun LockedBand(boss: LockedBoss, order: Int, modifier: Modifier = Modifier) {
    val entrance = LocalEntrance.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { climbingBand(Slate, entrance.line(4 + order)) }
            .semantics(mergeDescendants = true) {} // Read aloud as one: the name, and that it comes later.
            .padding(start = 24.dp, end = 16.dp, bottom = 38.dp),
    ) {
        Shape(boss.shape, size = 106.dp, modifier = Modifier.glideIn(entrance, From.Left, order))
        Column(
            Modifier
                .weight(1f)
                .glideIn(entrance, From.Right, order),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_lock),
                    contentDescription = null, // The text below says it.
                    tint = Paper,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = stringResource(boss.name),
                    color = Paper,
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            Text(
                text = stringResource(R.string.bosses_locked),
                color = Muted,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** A boss's dark shape, as large as fits into a square of this [size]. */
@Composable
private fun Shape(@DrawableRes picture: Int, size: Dp, modifier: Modifier = Modifier) {
    val image = ImageBitmap.imageResource(picture)
    Canvas(modifier.size(size)) {
        // Whole numbers only, like the sprites.
        val scale = min(this.size.width / image.width, this.size.height / image.height).toInt().coerceAtLeast(1)
        val topLeft = IntOffset(
            x = (this.size.width.toInt() - image.width * scale) / 2,
            y = (this.size.height.toInt() - image.height * scale) / 2,
        )
        drawPixelArt(image, topLeft, scale)
    }
}

/**
 * Both edges climb to the right, over the end of the band above. There is an ink line on top.
 * [progress] is how far the band has glided in.
 */
private fun DrawScope.climbingBand(color: Color, progress: Float) = glideIn(progress) {
    climbing(Ink, top = -EdgeLine.toPx())
    climbing(color, top = 0f)
}

private fun DrawScope.climbing(color: Color, top: Float) {
    val climb = EdgeClimb.toPx()
    val path = Path().apply {
        moveTo(0f, top)
        lineTo(size.width, top - climb)
        lineTo(size.width, size.height - climb)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, color)
}

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun BossesPreview() {
    RepRaidTheme { BossesScreen(AllBosses, onFight = {}) }
}

@Preview(widthDp = 360, heightDp = 592, fontScale = 1.5f)
@Composable
private fun BossesBigTextPreview() {
    RepRaidTheme(FemaleHeroColors) { BossesScreen(AllBosses, onFight = {}) }
}

/** What the list looks like once there is somebody else to fight. */
@Preview(widthDp = 384, heightDp = 900)
@Composable
private fun TwoOpponentsPreview() {
    val second = Opponent("second", Boss(health = 700), SnoozeSlimeSprites)
    RepRaidTheme { BossesScreen(listOf(SnoozeSlimeOpponent, second) + AllBosses.drop(1), onFight = {}) }
}
