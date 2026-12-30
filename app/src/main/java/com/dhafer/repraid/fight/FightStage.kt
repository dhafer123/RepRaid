package com.dhafer.repraid.fight

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.dhafer.repraid.reps.Depth
import com.dhafer.repraid.reps.Exercise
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

/**
 * The hero on the left and the boss on the right, on one pixel grid. It plays the hit in [strike].
 * Between two hits the hero does what the player does, and [depth] is how far down that is.
 */
@Composable
fun FightStage(
    strike: Strike,
    hero: Hero,
    exercise: Exercise,
    depth: Depth,
    bossSprites: BossSprites,
    modifier: Modifier = Modifier,
) {
    val copying = hero.doing(exercise)
    val attack = hero.attacking(exercise)
    val images = (
        hero.idle.frames + copying.frames + attack.frames + bossSprites.idle.frames + bossSprites.tired.frames +
            listOf(bossSprites.hit, bossSprites.criticalHit, bossSprites.defeated)
        ).associateWith { ImageBitmap.imageResource(it) }

    val heroStep by rememberStep(hero.idle)
    val idleStep by rememberStep(bossSprites.idle)
    val tiredStep by rememberStep(bossSprites.tired)

    Canvas(modifier.aspectRatio(STAGE_WIDTH / STAGE_HEIGHT.toFloat())) {
        // The steps and the time are read only in here, so the animations redraw but never recompose.
        val strength = strike.strength
        val moment = strike.moment
        val shownFight = strike.shownFight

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
        when {
            moment.attackFrame != null -> stand(attack.frames[moment.attackFrame], attack.feet, heroX)
            // Standing up, the hero breathes. In a push-up, up is a picture too: with straight arms.
            exercise == Exercise.Squats && depth == Depth.Up -> stand(hero.idle.frameAt(heroStep), hero.idle.feet, heroX)
            else -> stand(copying.frames[depth.ordinal], copying.feet, heroX) // From up to down.
        }
    }
}

private val WhiteFlash = ColorFilter.tint(Color.White, BlendMode.SrcIn)

@Preview
@Composable
private fun FightStagePreview() {
    RepRaidTheme {
        FightStage(
            strike = rememberStrike(Fight(SnoozeSlime)),
            hero = Hero.Male,
            exercise = Exercise.Squats,
            depth = Depth.Up,
            bossSprites = SnoozeSlimeSprites,
            modifier = Modifier
                .width(384.dp)
                .background(MaleHeroColors.base),
        )
    }
}
