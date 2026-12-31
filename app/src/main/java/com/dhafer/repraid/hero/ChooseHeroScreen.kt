package com.dhafer.repraid.hero

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.sound.withTapSound
import com.dhafer.repraid.ui.ENTRANCE_MS
import com.dhafer.repraid.ui.Entrance
import com.dhafer.repraid.ui.From
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.SlantedShape
import com.dhafer.repraid.ui.Sprite
import com.dhafer.repraid.ui.areAnimationsOff
import com.dhafer.repraid.ui.glideIn
import com.dhafer.repraid.ui.slash
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme
import kotlinx.coroutines.launch

/** Asked once, on the first launch. From then on, only the chosen hero appears. */
@Composable
fun ChooseHeroScreen(onContinue: (Hero) -> Unit, modifier: Modifier = Modifier) {
    var chosen by rememberSaveable { mutableStateOf(Hero.Male) }
    val entrance = LocalEntrance.current
    // A tap on a hero sends new lines over their side, and the hero hops.
    val taps = remember { Hero.entries.associateWith { Animatable(1f) } }
    val linesBehind = remember { taps.mapValues { (_, tap) -> Entrance(lines = { tap.value }) } }
    val scope = rememberCoroutineScope()
    val animationsOff = areAnimationsOff()

    Column(
        modifier
            .fillMaxSize()
            .drawBehind { twoSides(entrance, linesBehind) },
    ) {
        Text(
            text = stringResource(R.string.choose_hero_title),
            color = Paper,
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind { glideIn(entrance.line(4)) { header() } }
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 52.dp)
                .glideIn(entrance, From.Left, order = 1)
                .semantics { heading() },
        )
        // The background has the blue side on the left in every language, so its hero has to stay there too.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                Modifier
                    .weight(1f)
                    .selectableGroup(),
            ) {
                for (hero in Hero.entries) {
                    HeroSide(
                        hero = hero,
                        isChosen = hero == chosen,
                        hop = { taps.getValue(hero).value },
                        onClick = {
                            chosen = hero
                            if (!animationsOff) {
                                scope.launch {
                                    val lines = taps.getValue(hero)
                                    lines.snapTo(0f)
                                    lines.animateTo(1f, tween(ENTRANCE_MS, easing = LinearEasing))
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .glideIn(entrance, if (hero == Hero.Male) From.Left else From.Right),
                    )
                }
            }
        }
        SlantedButton(
            text = stringResource(R.string.choose_hero_continue),
            onClick = { onContinue(chosen) },
            color = Paper,
            border = BorderStroke(4.dp, Ink),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp)
                .glideIn(entrance, From.Below, order = 2),
        )
    }
}

@Composable
private fun HeroSide(
    hero: Hero,
    isChosen: Boolean,
    /** From 0 to 1 after a tap, and 1 the rest of the time. */
    hop: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The two slabs change together with the lines, not in one jump.
    val slab = tween<Color>(SLAB_MS)
    val nameColor by animateColorAsState(if (isChosen) Paper else Ink, slab, label = "name")
    val nameSlabColor by animateColorAsState(if (isChosen) Ink else Paper, slab, label = "name slab")
    val chosen = animateFloatAsState(
        targetValue = if (isChosen) 1f else 0f,
        // Out is quicker than in, so there are never two for long.
        animationSpec = if (isChosen) {
            tween(ENTRANCE_MS, easing = LinearEasing)
        } else {
            tween(ENTRANCE_MS / 2, easing = LinearOutSlowInEasing)
        },
        label = "chosen",
    )
    val chosenSlab = remember { Entrance(lines = { chosen.value }) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
        modifier = modifier
            .fillMaxHeight()
            // No ripple, because it would be a dark, straight box around the hero. The lines answer the tap.
            .selectable(
                selected = isChosen,
                interactionSource = null,
                indication = null,
                role = Role.RadioButton,
                onClick = withTapSound(onClick),
            ),
    ) {
        // Glides in for the chosen hero and out for the other one. Its place is always there, so nothing else moves.
        // Screen readers say "selected" instead.
        Slab(
            text = stringResource(R.string.choose_hero_chosen),
            textColor = Ink,
            color = Paper,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .glideIn(chosenSlab, if (hero == Hero.Male) From.Left else From.Right)
                .clearAndSetSemantics {},
        )
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier.weight(1f),
        ) {
            // The shape of the wider hero for both, so both get equally big pixels.
            Sprite(
                animation = hero.idle,
                startDelayMillis = if (hero == Hero.Male) 0 else 900, // They don't move like one person.
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .aspectRatio(71f / 113f)
                    .graphicsLayer { translationY = -HopHeight.toPx() * hopAt(hop()) },
            )
        }
        Spacer(Modifier.height(12.dp))
        Slab(
            text = stringResource(hero.label),
            textColor = nameColor,
            color = nameSlabColor,
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}

private const val SLAB_MS = 120

private val HopHeight = 16.dp

/** How long a hop takes, as a part of the time that the lines need. */
private const val HOP_PART = 0.45f

/** Up and down again: 0 on the ground, 1 at the highest point. */
private fun hopAt(progress: Float): Float {
    val time = (progress / HOP_PART).coerceAtMost(1f)
    return 4 * time * (1 - time)
}

/** A short text on a leaning slab. */
@Composable
private fun Slab(text: String, textColor: Color, color: Color, style: TextStyle, modifier: Modifier = Modifier) {
    val shape = SlantedShape(slant = 10.dp)
    Text(
        text = text,
        color = textColor,
        style = style,
        modifier = modifier
            .clip(shape)
            .background(color)
            .border(3.dp, Ink, shape)
            .padding(horizontal = 22.dp, vertical = 6.dp),
    )
}

/** The dark top. Its lower edge climbs to the right. */
private fun DrawScope.header() {
    val path = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width, size.height - 36.dp.toPx())
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, Ink)
}

/** Each hero's colors on their own side, with a leaning ink line in between. */
private fun DrawScope.twoSides(entrance: Entrance, linesBehind: Map<Hero, Entrance>) {
    val top = Offset(size.width * 0.6f, 0f)
    val bottom = Offset(size.width * 0.4f, size.height)
    val right = Path().apply {
        moveTo(top.x, top.y)
        lineTo(size.width, 0f)
        lineTo(size.width, size.height)
        lineTo(bottom.x, bottom.y)
        close()
    }
    side(Hero.Male.colors, down = 0f, entrance, linesBehind.getValue(Hero.Male), from = 0f, to = top.x)
    clipPath(right) {
        val lines = linesBehind.getValue(Hero.Female)
        side(Hero.Female.colors, down = 0.12f, entrance, lines, from = bottom.x, to = size.width)
    }
    glideIn(entrance.line(3)) { drawLine(Ink, top, bottom, strokeWidth = 12.dp.toPx()) }
}

/**
 * The lines come in with the screen. After a tap, new ones glide over the old ones, like when a screen changes.
 * This side goes [from] the left end [to] the right one.
 */
private fun DrawScope.side(
    colors: HeroColors,
    down: Float,
    entrance: Entrance,
    tapped: Entrance,
    from: Float,
    to: Float,
) {
    glideIn(entrance.line(0)) { drawRect(colors.base) }
    glideIn(entrance.line(1)) { slash(colors.light, leftTop = 0.3f + down, leftBottom = 0.5f + down) }
    glideIn(entrance.line(2)) { slash(Paper, leftTop = 0.6f + down, leftBottom = 0.74f + down) }

    if (tapped.isDone) return
    glideIn(tapped.line(0), from, to) { drawRect(Paper) }
    glideIn(tapped.line(1), from, to) { drawRect(colors.light) }
    glideIn(tapped.line(2), from, to) { drawRect(colors.base) }
    glideIn(tapped.line(4), from, to) { slash(colors.light, leftTop = 0.3f + down, leftBottom = 0.5f + down) }
    glideIn(tapped.line(5), from, to) { slash(Paper, leftTop = 0.6f + down, leftBottom = 0.74f + down) }
}

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun ChooseHeroPreview() {
    RepRaidTheme { ChooseHeroScreen(onContinue = {}) }
}

@Preview(widthDp = 360, heightDp = 592, fontScale = 1.5f)
@Composable
private fun ChooseHeroBigTextPreview() {
    RepRaidTheme { ChooseHeroScreen(onContinue = {}) }
}
