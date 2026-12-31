package com.dhafer.repraid.fight

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.sound.GameSound
import com.dhafer.repraid.sound.LocalGameSounds
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.Sprite
import com.dhafer.repraid.ui.asTextSize
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** Plays the [intro] on top of whatever is there. A tap skips it. */
@Composable
fun VersusScreen(intro: VersusIntro, hero: Hero, boss: BossSprites, modifier: Modifier = Modifier) {
    val sounds = LocalGameSounds.current
    if (!intro.isPlaying) return
    Versus(
        moment = { intro.moment },
        hero = hero,
        boss = boss,
        modifier = if (intro.isLeaving) {
            modifier
        } else {
            modifier.clickable(
                interactionSource = null,
                indication = null, // Android's own answer to a touch is a dark box.
                onClickLabel = stringResource(R.string.versus_skip),
                onClick = {
                    if (intro.isCovering) sounds.play(GameSound.Tap)
                    intro.skip()
                },
            )
        },
    )
}

/** The hero's side glides in from the left and the boss's side from the right, along the line between them. */
@Composable
private fun Versus(moment: () -> VersusMoment, hero: Hero, boss: BossSprites, modifier: Modifier = Modifier) {
    val colors = LocalHeroColors.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        val places = if (maxWidth > maxHeight) widePlaces(maxWidth, maxHeight) else tallPlaces(maxWidth, maxHeight)
        Side(moment, from = -1, places.isWide, drawColors = { heroSide(colors, places.isWide) }) {
            Fighter(moment, from = -1) {
                Sprite(
                    animation = hero.idle,
                    modifier = Modifier
                        .offset(x = places.heroLeft)
                        .size(places.heroWidth, places.heroFeet)
                        .statusBarsPadding(),
                )
            }
        }
        Side(moment, from = 1, places.isWide, drawColors = { bossSide(places.isWide) }) {
            Fighter(moment, from = 1) {
                Sprite(
                    animation = boss.idle,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(bottom = places.bossFeet, end = 8.dp)
                        .size(places.bossWidth, places.bossHeight),
                )
                val nameSize = 52.dp.asTextSize()
                OutlinedText(
                    text = stringResource(boss.name),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = nameSize, lineHeight = nameSize),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 24.dp, bottom = 16.dp),
                )
            }
        }
        val versusSize = VERSUS_SIZE.asTextSize()
        OutlinedText(
            text = stringResource(R.string.home_versus),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = versusSize, lineHeight = versusSize),
            outlineWidth = 10.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(x = places.versusX, y = places.versusY - VERSUS_SIZE / 2)
                .drawWithContent {
                    val size = moment().versusScale ?: return@drawWithContent
                    scale(size) { this@drawWithContent.drawContent() }
                },
        )
    }
}

/** Where things are, for a phone that stands ([isWide] false) or lies on its side. */
private class Places(
    val isWide: Boolean,
    val heroLeft: Dp,
    val heroWidth: Dp,
    val heroFeet: Dp,
    val bossWidth: Dp,
    val bossHeight: Dp,
    /** Above the bottom of the screen. */
    val bossFeet: Dp,
    /** The middle of the "VS": to the right of the middle of the screen, and from the top. */
    val versusX: Dp,
    val versusY: Dp,
)

/** The hero above the line, the boss below it. */
private fun tallPlaces(width: Dp, height: Dp) = Places(
    isWide = false,
    heroLeft = width * -0.08f, // Wide enough that both heroes get the same height, although one is wider.
    heroWidth = width * 0.76f,
    heroFeet = height * TALL_LINE - width * CLIMB * 0.3f + 10.dp, // A bit over the line.
    bossWidth = width * 0.76f,
    bossHeight = height * 0.36f,
    bossFeet = 76.dp,
    versusX = width * 0.09f,
    versusY = height * TALL_LINE - width * CLIMB * 0.59f,
)

/** The hero left of the line, the boss right of it. */
private fun widePlaces(width: Dp, height: Dp) = Places(
    isWide = true,
    heroLeft = 0.dp,
    heroWidth = width * 0.42f,
    heroFeet = height * 0.94f,
    bossWidth = width * 0.42f,
    bossHeight = height * 0.66f,
    bossFeet = 68.dp,
    versusX = 0.dp,
    versusY = height * 0.5f,
)

/** One half of the screen. [from] is -1 for the left and 1 for the right. Only the drawing moves. */
@Composable
private fun Side(
    moment: () -> VersusMoment,
    from: Int,
    isWide: Boolean,
    drawColors: DrawScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                val away = moment().sidesAway * from
                if (away == -1f || away == 1f) return@drawWithContent
                val x = away * (size.width + reach())
                // Standing, both sides glide along the line between them. Lying, they close like two doors.
                translate(left = x, top = if (isWide) 0f else -x * CLIMB) { this@drawWithContent.drawContent() }
            }
            .drawBehind(drawColors),
        content = content,
    )
}

/** The hero or the boss, who gets to their side a bit later than the colors. */
@Composable
private fun Fighter(moment: () -> VersusMoment, from: Int, content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                val now = moment()
                val x = from * (now.fightersAway * size.width + now.push * 10.dp.toPx())
                translate(left = x) { this@drawWithContent.drawContent() }
            },
        content = content,
    )
}

/** How much the line between the sides climbs, like the lines on the other screens. */
private const val CLIMB = 0.4f

private val VERSUS_SIZE = 156.dp

/** Where the line starts on the left, as a part of the height. */
private const val TALL_LINE = 0.58f

/** Lying, the line is much steeper. This is how far it leans, as a part of the width. */
private const val WIDE_LEAN = 0.16f

/** So much of each side is out of the screen, because its front end is cut straight across. */
private fun DrawScope.reach() = CLIMB * size.height + 48.dp.toPx()

private fun DrawScope.heroSide(hero: HeroColors, isWide: Boolean) {
    val whole = size.width + size.height
    val part = if (isWide) size.width else size.height
    // Both sides reach over the line a bit, so nothing shines through between them.
    stripe(Ink, isWide, near = -1.dp.toPx(), far = whole)
    // Its light color goes ahead, like in front of the other screens.
    stripe(hero.light, isWide, near = 5.dp.toPx(), far = whole)
    stripe(hero.base, isWide, near = 5.dp.toPx(), far = whole, behind = 40.dp.toPx())
    stripe(Paper, isWide, near = part * 0.06f, far = part * 0.22f, behind = 40.dp.toPx())
    stripe(hero.light, isWide, near = part * 0.22f, far = part * 0.31f, behind = 40.dp.toPx())
}

/** The same half as the hero's, turned around. */
private fun DrawScope.bossSide(isWide: Boolean) {
    val whole = size.width + size.height
    val middle = Offset(size.width / 2, if (isWide) size.height / 2 else size.height * TALL_LINE - size.width / 2 * CLIMB)
    rotate(180f, middle) {
        stripe(Ink, isWide, near = -1.dp.toPx(), far = whole)
        stripe(BossRed, isWide, near = 5.dp.toPx(), far = whole)
    }
}

/**
 * A stripe on the hero's side, along the line in the middle. [near] and [far] are how far its two edges are from
 * that line. Its front end is out of the screen on the right, and [behind] is how much later it comes.
 */
private fun DrawScope.stripe(color: Color, isWide: Boolean, near: Float, far: Float, behind: Float = 0f) {
    val path = Path()
    if (isWide) {
        val top = size.width * (0.5f + WIDE_LEAN / 2)
        val bottom = size.width * (0.5f - WIDE_LEAN / 2)
        path.moveTo(top - near, 0f)
        path.lineTo(bottom - near, size.height)
        path.lineTo(bottom - far, size.height)
        path.lineTo(top - far, 0f)
    } else {
        val left = -size.width
        val front = size.width + reach() - behind
        val back = (far - near) * CLIMB / (1 + CLIMB * CLIMB) // The far corner, straight across from the near one.
        fun line(x: Float) = size.height * TALL_LINE - x * CLIMB
        path.moveTo(left, line(left) - near)
        path.lineTo(front, line(front) - near)
        path.lineTo(front - back, line(front - back) - far)
        path.lineTo(left, line(left) - far)
    }
    path.close()
    drawPath(path, color)
}

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun VersusPreview() = PreviewVersus(Hero.Male)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun VersusFemalePreview() = PreviewVersus(Hero.Female)

@Preview(widthDp = 360, heightDp = 592, fontScale = 1.5f)
@Composable
private fun VersusSmallPreview() = PreviewVersus(Hero.Female)

@Preview(widthDp = 832, heightDp = 384)
@Composable
private fun VersusOnItsSidePreview() = PreviewVersus(Hero.Male)

@Composable
private fun PreviewVersus(hero: Hero) {
    RepRaidTheme(hero.colors) { Versus({ VersusMoment(VERSUS_SETTLED_MS) }, hero, SnoozeSlimeSprites) }
}
