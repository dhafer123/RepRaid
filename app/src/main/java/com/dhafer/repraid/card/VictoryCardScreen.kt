package com.dhafer.repraid.card

import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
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
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.glideIn
import com.dhafer.repraid.ui.glidingBackground
import com.dhafer.repraid.ui.slash
import com.dhafer.repraid.ui.theme.Critical
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The victory card of a won [fight], and the button to keep it. What the player sees here is the picture itself, only smaller. */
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
                .height(maxHeight.coerceAtLeast(590.dp))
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
            SaveImage(card, fight, Modifier.glideIn(entrance, From.Below, order = 2))
        }
    }
}

/** The button that puts the [card] into the gallery, and afterwards the words that it is there. */
@Composable
private fun SaveImage(card: ImageBitmap?, fight: FinishedFight, modifier: Modifier = Modifier) {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val newestCard by rememberUpdatedState(card)
    var isSaving by remember { mutableStateOf(false) }
    var isSaved by rememberSaveable { mutableStateOf(false) }
    var hasFailed by rememberSaveable { mutableStateOf(false) }

    /** Ignores a second tap while the first one is still being saved. */
    fun save(write: (Bitmap) -> Unit) {
        if (isSaving) return
        isSaving = true
        scope.launch {
            val picture = snapshotFlow { newestCard }.filterNotNull().first().asAndroidBitmap()
            hasFailed = try {
                withContext(Dispatchers.IO) { write(picture) }
                false
            } catch (e: IOException) {
                Log.e("VictoryCard", "The card wasn't saved", e)
                true
            }
            isSaved = !hasFailed
            isSaving = false
        }
    }

    // Android 9 needs a permission for the gallery. Its own window for saving files doesn't, and the player picks the place.
    val chooseFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(CARD_FILE_TYPE)) { place ->
        if (place != null) save { resolver.write(it, place) }
    }
    val hasGallery = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .heightIn(min = 56.dp), // The words need as much space as the button, so the card doesn't move.
    ) {
        if (isSaved) Saved(fight, hasGallery)
        if (hasFailed) {
            Text(
                text = stringResource(R.string.card_not_saved),
                color = Paper,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, // Read aloud when it shows up.
            )
        }
        if (!isSaved) {
            SlantedButton(
                text = stringResource(R.string.card_save),
                onClick = {
                    val fileName = cardFileName(fight)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        save { resolver.saveToGallery(it, fileName) }
                    } else {
                        chooseFile.launch(fileName)
                    }
                },
                icon = painterResource(R.drawable.ic_save),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Cheers for the player, and says where the picture is. */
@Composable
private fun Saved(fight: FinishedFight, isInGallery: Boolean) {
    val cheers = stringArrayResource(R.array.card_saved)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            // The time of the victory picks one, so turning the phone doesn't change it.
            text = cheers[(fight.finishedAt % cheers.size).toInt()],
            color = Critical,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall,
        )
        if (isInGallery) {
            Text(
                text = stringResource(R.string.card_place, CARD_ALBUM),
                color = Paper,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
            )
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
