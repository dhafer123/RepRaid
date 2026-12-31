package com.dhafer.repraid.card

import android.content.Context
import android.content.res.Resources
import android.text.format.DateUtils
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import com.dhafer.repraid.R
import com.dhafer.repraid.fight.BossSprites
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.drawPixelArt
import com.dhafer.repraid.ui.slash
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.Typography

/** The size of the picture in pixels, the same on every phone. */
const val CARD_WIDTH = 1080
const val CARD_HEIGHT = 1728

private const val BORDER = 16f
private const val MARGIN = 44f

/** Screen pixels for each art pixel. The hero is the winner, so it is bigger. */
internal const val CARD_HERO_SCALE = 5
internal const val CARD_BOSS_SCALE = 3

/** Where the beaten boss lies, and how far up it may reach, from the top of the picture. */
internal const val CARD_BOSS_BOTTOM = 330
internal const val CARD_BOSS_TOP = 30

/** Where the hero's feet are, from the top of the picture. */
internal const val CARD_HERO_BOTTOM = 1_208

/**
 * The victory card of a won [fight], as a picture.
 *
 * It is drawn straight into the picture and not on the screen. That way it is sharp and complete on every phone,
 * whatever the size of its screen or its text. This takes a moment, so call it away from the main thread.
 */
fun drawVictoryCard(context: Context, hero: Hero, boss: BossSprites, fight: FinishedFight): ImageBitmap {
    val resources = context.resources
    val card = createBitmap(CARD_WIDTH, CARD_HEIGHT).asImageBitmap()
    val onePixel = Density(density = 1f, fontScale = 1f) // One dp and one sp are one pixel of the picture.
    val lettering = Lettering(TextMeasurer(createFontFamilyResolver(context), onePixel, LayoutDirection.Ltr))

    CanvasDrawScope().draw(
        density = onePixel,
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(card),
        size = Size(card.width.toFloat(), card.height.toFloat()),
    ) {
        drawRect(Paper)
        inset(BORDER) {
            clipRect { background(hero.colors) }
        }
        lettering.run { knockOut(resources.getString(R.string.card_knock_out)) }
        fighters(
            hero = ImageBitmap.imageResource(resources, hero.victory.frames.first()),
            boss = ImageBitmap.imageResource(resources, boss.defeated),
        )
        lettering.run {
            result(
                headline = resources.cardHeadline(boss, fight),
                score = resources.cardScore(fight),
                light = hero.colors.light,
            )
            footer(app = resources.getString(R.string.app_name), date = date(context, fight.finishedAt))
        }
    }
    return card
}

/** The boss and the reps, on two lines. */
fun Resources.cardHeadline(boss: BossSprites, fight: FinishedFight): String = getQuantityString(
    when (fight.exercise) {
        Exercise.Squats -> R.plurals.card_squats
        Exercise.PushUps -> R.plurals.card_push_ups
    },
    fight.reps,
    fight.reps,
    getString(boss.name),
)

fun Resources.cardScore(fight: FinishedFight): String =
    getString(R.string.card_score, fight.formScore, fight.bestCombo)

/** In the phone's language, always with the year, because pictures get old. */
private fun date(context: Context, millis: Long): String = DateUtils.formatDateTime(
    context,
    millis,
    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_ABBREV_MONTH,
)

/** The hero's colors, with the boss's red in the corner. */
private fun DrawScope.background(hero: HeroColors) {
    drawRect(hero.base)
    val corner = Path().apply {
        moveTo(size.width * 0.565f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width, size.height * 0.36f)
        lineTo(size.width * 0.465f, size.height * 0.36f) // The end is under the white line.
        close()
    }
    drawPath(corner, BossRed)
    slash(Paper, leftTop = 0.36f, leftBottom = 0.65f)
    slash(hero.light, leftTop = 0.65f, leftBottom = 0.77f)
    slash(Ink, leftTop = 0.77f, leftBottom = 2f)
}

private fun DrawScope.fighters(hero: ImageBitmap, boss: ImageBitmap) {
    drawPixelArt(
        image = boss,
        topLeft = IntOffset(
            x = CARD_WIDTH - boss.width * CARD_BOSS_SCALE - 30,
            // On one line with the title. A high one, like the golem's spring, starts at the top and stands a bit lower.
            y = (CARD_BOSS_BOTTOM - boss.height * CARD_BOSS_SCALE).coerceAtLeast(CARD_BOSS_TOP),
        ),
        scale = CARD_BOSS_SCALE,
    )
    drawPixelArt(
        image = hero,
        topLeft = IntOffset(
            x = (CARD_WIDTH - hero.width * CARD_HERO_SCALE) / 2,
            y = CARD_HERO_BOTTOM - hero.height * CARD_HERO_SCALE,
        ),
        scale = CARD_HERO_SCALE,
    )
}

/** Writes on the picture. Sizes are in its pixels. */
private class Lettering(private val measurer: TextMeasurer) {

    fun DrawScope.knockOut(text: String) {
        val layout = measure(text, Typography.displayLarge, size = 220f)
        val topLeft = Offset(MARGIN + 28f, 84f)
        rotate(degrees = -5f, pivot = topLeft) { outlined(layout, topLeft, outline = 18f) }
    }

    fun DrawScope.result(headline: String, score: String, light: Color) {
        val left = BORDER + MARGIN
        val layout = measure(headline, Typography.displayLarge, size = 126f, maxWidth = size.width - 2 * left)
        val top = CARD_HERO_BOTTOM + 12f
        outlined(layout, Offset(left, top), outline = 12f)
        val scoreLayout = measure(score, Typography.titleLarge, size = 60f, maxWidth = size.width - 2 * left)
        drawText(scoreLayout, light, Offset(left, top + layout.size.height + 10f))
    }

    fun DrawScope.footer(app: String, date: String) {
        val left = BORDER + MARGIN
        val bottom = size.height - BORDER - 24f
        val appLayout = measure(app, Typography.displayLarge, size = 60f)
        val dateLayout = measure(date, Typography.bodyLarge, size = 52f)
        drawText(appLayout, Paper, Offset(left, bottom - appLayout.size.height))
        // On one line with the name, although the letters are smaller.
        val baseline = bottom - appLayout.size.height + appLayout.firstBaseline
        drawText(dateLayout, Paper, Offset(size.width - left - dateLayout.size.width, baseline - dateLayout.firstBaseline))
    }

    /** Smaller than [size] when it would be wider than [maxWidth], for a boss with a long name. */
    private fun measure(text: String, style: TextStyle, size: Float, maxWidth: Float = Float.MAX_VALUE): TextLayoutResult {
        val layout = measurer.measure(text, style.copy(fontSize = size.sp, lineHeight = size.sp), softWrap = false)
        if (layout.size.width <= maxWidth) return layout
        return measure(text, style, size * maxWidth / layout.size.width * 0.99f, maxWidth)
    }

    /** The same letters as [com.dhafer.repraid.ui.OutlinedText]. */
    private fun DrawScope.outlined(layout: TextLayoutResult, topLeft: Offset, outline: Float) {
        for (part in listOf(1f, 0.66f, 0.33f)) {
            drawText(layout, Ink, topLeft, drawStyle = Stroke(width = 2 * outline * part, join = StrokeJoin.Round))
        }
        drawText(layout, Paper, topLeft, drawStyle = Fill) // The text remembers the stroke from before.
    }
}
