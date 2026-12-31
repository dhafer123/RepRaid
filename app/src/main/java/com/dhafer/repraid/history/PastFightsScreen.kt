package com.dhafer.repraid.history

import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.bosses.AllBosses
import com.dhafer.repraid.bosses.ListedBoss
import com.dhafer.repraid.bosses.opponent
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.From
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedShape
import com.dhafer.repraid.ui.drawPixelArt
import com.dhafer.repraid.ui.glideIn
import com.dhafer.repraid.ui.glidingBackground
import com.dhafer.repraid.ui.theme.FemaleHeroColors
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Muted
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme
import com.dhafer.repraid.ui.theme.Slate

/** All won fights with their date, boss, reps and form score, the newest first. */
@Composable
fun PastFightsScreen(
    /** Null until they are loaded, and a failure when they can't be read. */
    fights: Result<List<FinishedFight>>?,
    bosses: List<ListedBoss>,
    modifier: Modifier = Modifier,
) {
    val entrance = LocalEntrance.current
    val titleColor = LocalHeroColors.current.base
    Box(
        modifier
            .fillMaxSize()
            .glidingBackground(entrance, LocalHeroColors.current),
    ) {
        val loaded = fights?.getOrNull()
        when {
            // Not an empty list, because that would forget how far the player had scrolled before turning the phone.
            fights == null -> Title()
            loaded == null -> Message(stringResource(R.string.past_fights_unreadable))
            loaded.isEmpty() -> Message(stringResource(R.string.past_fights_none))
            else -> LazyColumn(
                // Below the last fight, there is room for the phone's own buttons.
                contentPadding = WindowInsets.navigationBars.asPaddingValues(),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(contentType = "title") { Title() }
                itemsIndexed(loaded, key = { _, fight -> fight.id }, contentType = { _, _ -> "fight" }) { index, fight ->
                    PastFight(
                        fight = fight,
                        bosses = bosses,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                            .glideIn(entrance, From.Right, order = index),
                    )
                }
            }
        }
        if (entrance.isDone) {
            // The title's color stays behind the clock, so that the fights don't scroll through it.
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(titleColor),
            )
        }
    }
}

@Composable
private fun Title(modifier: Modifier = Modifier) {
    val entrance = LocalEntrance.current
    val color = LocalHeroColors.current.base
    OutlinedText(
        text = stringResource(R.string.past_fights_title),
        style = MaterialTheme.typography.displaySmall,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { glideIn(entrance.line(3)) { titleBand(color) } }
            .statusBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 52.dp)
            .glideIn(entrance, From.Left)
            .semantics { heading() },
    )
}

/** What to say when there is no list to show. */
@Composable
private fun Message(text: String) {
    Column {
        Title()
        Text(
            text = text,
            color = Paper,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .glideIn(LocalEntrance.current, From.Left, order = 1),
        )
    }
}

@Composable
private fun PastFight(fight: FinishedFight, bosses: List<ListedBoss>, modifier: Modifier = Modifier) {
    val sprites = bosses.opponent(fight.bossId).sprites
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(Slate, SlantedShape(slant = 16.dp))
            .semantics(mergeDescendants = true) {} // Read aloud as one.
            .padding(start = 24.dp, end = 28.dp, top = 8.dp, bottom = 10.dp),
    ) {
        BeatenBoss(sprites.defeated)
        Column(Modifier.weight(1f)) {
            Text(text = stringResource(sprites.name), color = Paper, style = MaterialTheme.typography.titleLarge)
            Text(
                text = pluralStringResource(
                    when (fight.exercise) {
                        Exercise.Squats -> R.plurals.past_fight_squats
                        Exercise.PushUps -> R.plurals.past_fight_push_ups
                    },
                    fight.reps,
                    fight.reps,
                ),
                color = LocalHeroColors.current.light,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(text = dateAndTime(fight.finishedAt), color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = stringResource(R.string.victory_form_score),
                color = Muted,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(text = fight.formScore.toString(), color = Paper, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

/** In the phone's language, with its 12 or 24 hours. The year is only there when it isn't this one. */
@Composable
private fun dateAndTime(millis: Long): String = DateUtils.formatDateTime(
    LocalContext.current,
    millis,
    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL,
)

/** Lies on the bottom edge. The upper half of these pictures is empty, so it may reach out of this place. */
@Composable
private fun BeatenBoss(@DrawableRes picture: Int) {
    val image = ImageBitmap.imageResource(picture)
    Canvas(
        Modifier
            .width(60.dp)
            .height(36.dp),
    ) {
        val scale = (size.width / image.width).toInt().coerceAtLeast(1) // Whole numbers only, like the sprites.
        val topLeft = IntOffset(
            x = (size.width.toInt() - image.width * scale) / 2,
            y = size.height.toInt() - image.height * scale,
        )
        drawPixelArt(image, topLeft, scale)
    }
}

/** The lower edge climbs to the right. */
private fun DrawScope.titleBand(color: Color) {
    val bottom = size.height - 16.dp.toPx()
    val path = Path().apply {
        lineTo(size.width, 0f)
        lineTo(size.width, bottom - 28.dp.toPx())
        lineTo(0f, bottom)
        close()
    }
    drawPath(path, color)
}

private val PreviewFights = List(12) {
    val isSquats = it % 3 != 1
    FinishedFight(
        id = 12L - it,
        finishedAt = 1_798_700_700_000 - it * 100_000_000L,
        bossId = "snooze-slime",
        exercise = if (isSquats) Exercise.Squats else Exercise.PushUps,
        reps = if (isSquats) 18 + it else 24,
        formScore = if (isSquats) 97 - 2 * it else 88,
        bestCombo = 7,
    )
}

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun PastFightsPreview() {
    RepRaidTheme { PastFightsScreen(Result.success(PreviewFights), AllBosses) }
}

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun NoFightsPreview() {
    RepRaidTheme { PastFightsScreen(Result.success(emptyList()), AllBosses) }
}

@Preview(widthDp = 360, heightDp = 592, fontScale = 1.5f)
@Composable
private fun PastFightsBigTextPreview() {
    RepRaidTheme(FemaleHeroColors) { PastFightsScreen(Result.success(PreviewFights), AllBosses) }
}

@Preview(widthDp = 757, heightDp = 360)
@Composable
private fun PastFightsOnItsSidePreview() {
    RepRaidTheme { PastFightsScreen(Result.success(PreviewFights), AllBosses) }
}
