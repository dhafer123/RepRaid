package com.dhafer.repraid.fight

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.reps.Depth
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.reps.FormScore
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedShape
import com.dhafer.repraid.ui.asTextSize
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.Critical
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.Iron
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** The lower edge of the panel climbs this much from left to right, and has an ink line this thick. */
private val EdgeClimb = 26.dp
private val EdgeLine = 7.dp

/** The camera picture has to start this far above the lower end of the panel, so the climbing edge shows no gap. */
val FightPanelOverlap = EdgeClimb + EdgeLine

/**
 * The top of the fight: the boss's health, both fighters and the damage of each hit.
 * [maxStageHeight] keeps the fighters from filling a phone that is turned on its side.
 */
@Composable
fun FightPanel(
    strike: Strike,
    hero: Hero,
    exercise: Exercise,
    depth: Depth,
    bossSprites: BossSprites,
    modifier: Modifier = Modifier,
    maxStageHeight: Dp = Dp.Unspecified,
) {
    val heroColors = LocalHeroColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { twoCorners(heroColors) }
            // The quake shakes the health bar and the fighters. Read only while drawing, as it changes with every frame.
            .graphicsLayer { translationY = strike.shake.dp.toPx() }
            .statusBarsPadding()
            .padding(top = 12.dp, bottom = 40.dp),
    ) {
        BossHealth(strike.shownFight, bossSprites, Modifier.padding(horizontal = 16.dp), isHard = strike.isBossHard)
        Box(Modifier.padding(top = 16.dp)) {
            FightStage(
                strike = strike,
                hero = hero,
                exercise = exercise,
                depth = depth,
                bossSprites = bossSprites,
                modifier = Modifier.heightIn(max = maxStageHeight), // Otherwise as wide as the panel.
            )
            // Above the hero's head, so it covers nobody.
            Damage(strike, Modifier.offset(x = 6.dp, y = (-24).dp))
            // The combo was the player's, so it breaks there. The boss eats on its own side.
            when (strike.shownMove) {
                BossMove.Punish -> if (strike.isComboBroken) ComboBroken(strike, Modifier.offset(x = 6.dp, y = (-20).dp))
                BossMove.Snack -> Snack(
                    strike = strike,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-6).dp, y = (-24).dp),
                )
                BossMove.Quake -> HardSkin(
                    strike = strike,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-6).dp, y = (-20).dp),
                )
                null -> {}
            }
        }
    }
}

/** The boss's name and what it has left. The bar turns into iron while the boss [isHard]. */
@Composable
fun BossHealth(fight: Fight, bossSprites: BossSprites, modifier: Modifier = Modifier, isHard: Boolean = false) {
    val color = if (isHard) Iron else BossRed
    val left by animateFloatAsState(fight.bossHealth / fight.boss.health.toFloat(), label = "health")
    val slab = SlantedShape(slant = 12.dp)
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .background(Ink, slab)
            .drawBehind { healthBar(left, color) }
            .padding(horizontal = 22.dp, vertical = 7.dp),
    ) {
        Text(
            text = stringResource(bossSprites.name),
            color = Paper,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.boss_health, fight.bossHealth, fight.boss.health),
            color = Paper,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** How much the newest hit did. It jumps out when the punch arrives, floats up and fades away. */
@Composable
fun Damage(strike: Strike, modifier: Modifier = Modifier) {
    val hit = strike.shownHit ?: return
    val color = when (hit.strength) {
        HitStrength.Critical -> Critical
        HitStrength.Normal -> Paper
        HitStrength.Weak -> BossRed
    }
    // Both ignore the phone's font setting, because bigger ones would cover the fighters.
    val numberSize = 60.dp.asTextSize()
    val wordSize = 26.dp.asTextSize()
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.jumpOut(from = 0.3f, lengthMs = { strike.damageEndMs - PUNCH_MS }) { strike.ms - PUNCH_MS },
    ) {
        OutlinedText(
            text = stringResource(R.string.damage, hit.damage),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = numberSize, lineHeight = numberSize),
            color = color,
            modifier = Modifier.alignByBaseline(),
        )
        val word = when {
            hit.isBlocked -> R.string.hit_blocked
            hit.strength == HitStrength.Critical -> R.string.hit_critical
            hit.strength == HitStrength.Weak -> R.string.hit_weak
            else -> null
        }
        if (word != null) {
            OutlinedText(
                text = stringResource(word),
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = wordSize, lineHeight = wordSize),
                color = color,
                outlineWidth = 4.dp,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

/** The slam after a weak rep ended a combo. */
@Composable
private fun ComboBroken(strike: Strike, modifier: Modifier = Modifier) {
    val size = 34.dp.asTextSize()
    OutlinedText(
        text = stringResource(R.string.combo_broken),
        style = MaterialTheme.typography.headlineSmall.copy(fontSize = size, lineHeight = size),
        color = BossRed,
        outlineWidth = 5.dp,
        modifier = modifier.jumpOut(from = 0f, lengthMs = { MOVE_WORDS_END_MS - MOVE_LANDS_MS }) { strike.moveWordsMs },
    )
}

/** What the boss got back while the player was resting. */
@Composable
private fun Snack(strike: Strike, modifier: Modifier = Modifier) {
    val numberSize = 48.dp.asTextSize()
    val wordSize = 26.dp.asTextSize()
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.jumpOut(from = 1f, lengthMs = { MOVE_WORDS_END_MS - MOVE_LANDS_MS }) { strike.moveWordsMs },
    ) {
        OutlinedText(
            text = stringResource(R.string.boss_healed, strike.shownFight.healed),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = numberSize, lineHeight = numberSize),
            modifier = Modifier.alignByBaseline(),
        )
        OutlinedText(
            text = stringResource(R.string.boss_snack),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = wordSize, lineHeight = wordSize),
            outlineWidth = 4.dp,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

/** The boss landed, and now only critical hits do full damage. */
@Composable
private fun HardSkin(strike: Strike, modifier: Modifier = Modifier) {
    val size = 34.dp.asTextSize()
    OutlinedText(
        text = stringResource(R.string.boss_hard),
        style = MaterialTheme.typography.headlineSmall.copy(fontSize = size, lineHeight = size),
        outlineWidth = 5.dp,
        modifier = modifier.jumpOut(from = 1f, lengthMs = { MOVE_WORDS_END_MS - MOVE_LANDS_MS }) { strike.moveWordsMs },
    )
}

/**
 * Jumps out, floats up and fades away within [lengthMs]. Both times are read only while drawing.
 * [from] is the place that stays where it is, from 0 on the left to 1 on the right, so nothing jumps out of the screen.
 */
private fun Modifier.jumpOut(from: Float, lengthMs: () -> Int, shownMs: () -> Int) = graphicsLayer {
    transformOrigin = TransformOrigin(from, 0.8f)
    val ms = shownMs().toFloat()
    val size = 1.5f - 0.5f * (ms / 120).coerceIn(0f, 1f)
    scaleX = size
    scaleY = size
    translationY = -6.dp.toPx() * ms / lengthMs()
    alpha = ((lengthMs() - ms) / 250).coerceIn(0f, 1f)
}.padding(10.dp) // While it fades, everything outside is cut off, and the outlines need this much.

/** The critical hits in a row, and how much harder they make the next ones. One isn't a combo yet. */
@Composable
fun Combo(fight: Fight, modifier: Modifier = Modifier) {
    if (fight.combo < 2) return
    val slab = SlantedShape(slant = 10.dp)
    Text(
        text = stringResource(R.string.combo, fight.combo, fight.comboBonus),
        color = Ink,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
            .background(Paper, slab)
            .border(3.dp, Ink, slab)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    )
}

/** The colored part of the health bar. It gets shorter from the right, and leans like the slab around it. */
private fun DrawScope.healthBar(left: Float, color: Color) {
    if (left <= 0f) return
    val edge = 4.dp.toPx()
    val lean = 12.dp.toPx() * (size.height - 2 * edge) / size.height
    // The same lean, so the space around the color is even.
    val start = edge * 1.6f
    val length = (size.width - 2 * start - lean) * left
    val bar = Path().apply {
        moveTo(start + lean, edge)
        lineTo(start + lean + length, edge)
        lineTo(start + length, size.height - edge)
        lineTo(start, size.height - edge)
        close()
    }
    drawPath(bar, color)
}

/** The hero's corner on the left and the boss's on the right, with thick ink lines between and below them. */
private fun DrawScope.twoCorners(hero: HeroColors) {
    val line = EdgeLine.toPx()
    val climb = EdgeClimb.toPx()

    fun panel(bottom: Float) = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width, bottom - climb)
        lineTo(0f, bottom)
        close()
    }
    drawPath(panel(size.height), Ink)
    clipPath(panel(size.height - line)) {
        drawRect(hero.base)
        band(hero.light, top = 0.70f, bottom = 0.80f)
        band(Paper, top = 0.42f, bottom = 0.70f)

        val top = Offset(size.width * 0.62f, 0f)
        val bottom = Offset(size.width * 0.46f, size.height)
        val boss = Path().apply {
            moveTo(top.x, top.y)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(bottom.x, bottom.y)
            close()
        }
        drawPath(boss, BossRed)
        drawLine(Ink, top, bottom, strokeWidth = line * 1.3f)
    }
}

/** A stripe that climbs to the right. The numbers are its place at the left edge, as a part of the height. */
private fun DrawScope.band(color: Color, top: Float, bottom: Float) {
    val climb = size.width * 0.38f
    val path = Path().apply {
        moveTo(0f, size.height * top)
        lineTo(size.width, size.height * top - climb)
        lineTo(size.width, size.height * bottom - climb)
        lineTo(0f, size.height * bottom)
        close()
    }
    drawPath(path, color)
}

@Preview(widthDp = 384)
@Composable
private fun FightPanelPreview() = PreviewPanel(Fight(SnoozeSlime), Hero.Male, Depth.Down)

@Preview(widthDp = 384)
@Composable
private fun TiredBossPreview() = PreviewPanel(Fight(SnoozeSlime, bossHealth = 96), Hero.Female, Depth.Up)

@Preview(widthDp = 384)
@Composable
private fun ComboPreview() {
    val clean = FormScore(100, tip = null)
    RepRaidTheme { Combo(Fight(SnoozeSlime).hit(clean).hit(clean).hit(clean).hit(clean)) }
}

@Composable
private fun PreviewPanel(fight: Fight, hero: Hero, depth: Depth) {
    RepRaidTheme(hero.colors) {
        FightPanel(rememberStrike(fight), hero, Exercise.Squats, depth, SnoozeSlimeSprites)
    }
}
