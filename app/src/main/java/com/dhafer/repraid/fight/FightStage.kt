package com.dhafer.repraid.fight

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.SpriteAnimation
import com.dhafer.repraid.ui.drawPixelArt
import com.dhafer.repraid.ui.rememberStep
import com.dhafer.repraid.ui.theme.MaleHeroColors
import com.dhafer.repraid.ui.theme.RepRaidTheme
import kotlin.math.min
import kotlin.math.roundToInt

/** The room both fighters need, in art pixels. */
private const val STAGE_WIDTH = 268
private const val STAGE_HEIGHT = 144

/** On a wide stage the fighters don't stand farther apart than this. */
private const val WIDEST_STAGE = 320

/** From the edges of the stage to the feet, in art pixels. */
private const val HERO_FEET = 48
private const val BOSS_FEET = 70

/** How far the light of the punch reaches into the boss, in art pixels. */
private const val PUNCH_DEPTH = 30

/** The newest hit: the boss looks like in [before] until the punch arrives, and then like in [after]. */
private class Strike(val before: Fight, val after: Fight)

/**
 * The hero on the left and the boss on the right, on one pixel grid. Each new hit in [fight] is played once.
 * A hit that comes while the last one is still playing starts right away.
 */
@Composable
fun FightStage(
    fight: Fight,
    hero: Hero,
    exercise: Exercise,
    bossSprites: BossSprites,
    modifier: Modifier = Modifier,
) {
    val resting = remember(hero, exercise) { hero.resting(exercise) }
    val attack = hero.attacking(exercise)
    val images = (
        resting.frames + attack.frames + bossSprites.idle.frames + bossSprites.tired.frames +
            listOf(bossSprites.hit, bossSprites.criticalHit, bossSprites.defeated)
        ).associateWith { ImageBitmap.imageResource(it) }

    val heroStep by rememberStep(resting)
    val idleStep by rememberStep(bossSprites.idle)
    val tiredStep by rememberStep(bossSprites.tired)

    var strike by remember { mutableStateOf(Strike(fight, fight)) }
    var strikeMs by remember { mutableIntStateOf(HIT_END_MS) }
    LaunchedEffect(fight) {
        if (fight == strike.after) return@LaunchedEffect // Already there when the stage opened.
        strike = Strike(before = strike.after, after = fight)
        if (fight.lastHit == null) { // A new fight.
            strikeMs = HIT_END_MS
        } else {
            strikeMs = 0
            animate(0f, HIT_END_MS.toFloat(), animationSpec = tween(HIT_END_MS, easing = LinearEasing)) { ms, _ ->
                strikeMs = ms.toInt()
            }
        }
    }

    Canvas(modifier.aspectRatio(STAGE_WIDTH / STAGE_HEIGHT.toFloat())) {
        // The steps and the time are read only in here, so the animations redraw but never recompose.
        val strength = strike.after.lastHit?.strength ?: HitStrength.Normal
        val moment = hitMoment(strikeMs, strength)
        val shownFight = if (moment.hasLanded) strike.after else strike.before

        // Whole numbers only, for sharp pixels. Hero and boss share them, so their pixels have one size.
        val scale = min(size.width / STAGE_WIDTH, size.height / STAGE_HEIGHT).toInt().coerceAtLeast(1)
        val stageWidth = min(size.width.toInt() / scale, WIDEST_STAGE)
        val left = (size.width.toInt() - stageWidth * scale) / 2

        /** Puts the feet of a picture on the floor, [x] art pixels from the left. */
        fun stand(@DrawableRes picture: Int, feet: Int, x: Int, colorFilter: ColorFilter? = null) {
            val image = images.getValue(picture)
            val topLeft = IntOffset(left + (x - feet) * scale, size.height.toInt() - image.height * scale)
            drawPixelArt(image, topLeft, scale, colorFilter)
        }

        val bossX = stageWidth - BOSS_FEET
        stand(
            picture = when {
                moment.isBossHurt && strength == HitStrength.Critical -> bossSprites.criticalHit
                moment.isBossHurt -> bossSprites.hit
                shownFight.isWon -> bossSprites.defeated
                shownFight.isBossTired -> bossSprites.tired.frameAt(tiredStep)
                else -> bossSprites.idle.frameAt(idleStep)
            },
            feet = bossSprites.idle.feet,
            x = bossX + moment.push,
            colorFilter = if (moment.isFlashing) WhiteFlash else null,
        )

        // The punch ends at the right edge of the attack's pictures.
        val reach = images.getValue(attack.frames.last()).width - attack.feet
        val punchX = bossX - bossSprites.idle.feet + PUNCH_DEPTH - reach
        val heroX = HERO_FEET + (moment.dash * (punchX - HERO_FEET)).roundToInt()
        if (moment.attackFrame == null) {
            stand(resting.frameAt(heroStep), resting.feet, heroX)
        } else {
            stand(attack.frames[moment.attackFrame], attack.feet, heroX)
        }
    }
}

private val WhiteFlash = ColorFilter.tint(Color.White, BlendMode.SrcIn)

/** What the hero does between two hits: standing, or holding a push-up with straight arms. */
private fun Hero.resting(exercise: Exercise): SpriteAnimation = when (exercise) {
    Exercise.Squats -> idle
    Exercise.PushUps -> doing(exercise).let { pushUp ->
        SpriteAnimation(pushUp.frames.take(1), order = listOf(0), stepMillis = pushUp.stepMillis, feet = pushUp.feet)
    }
}

@Preview
@Composable
private fun FightStagePreview() {
    RepRaidTheme {
        FightStage(
            fight = Fight(SnoozeSlime),
            hero = Hero.Male,
            exercise = Exercise.Squats,
            bossSprites = SnoozeSlimeSprites,
            modifier = Modifier
                .width(384.dp)
                .background(MaleHeroColors.base),
        )
    }
}
