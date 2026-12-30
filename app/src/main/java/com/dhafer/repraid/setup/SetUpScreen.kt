package com.dhafer.repraid.setup

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.SlantedShape
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Muted
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** Choose the exercise, and see where the phone has to stand for it. */
@Composable
fun SetUpScreen(
    hero: Hero,
    exercise: Exercise,
    onChoose: (Exercise) -> Unit,
    isSoundOn: Boolean,
    onSoundChange: (Boolean) -> Unit,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        // On small screens and with big text, everything but the button scrolls.
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 32.dp),
            ) {
                Text(
                    text = stringResource(R.string.set_up_title),
                    color = Paper,
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                SoundSwitch(isSoundOn, onSoundChange)
            }
            ExerciseCards(exercise, onChoose)
            PhonePlace(hero, exercise)
            Steps(exercise)
        }
        SlantedButton(
            text = stringResource(R.string.set_up_open_camera),
            onClick = onOpenCamera,
            icon = painterResource(R.drawable.ic_camera),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp),
        )
    }
}

/** Turns the sounds of the fight on and off. White is on, like the chosen exercise. */
@Composable
private fun SoundSwitch(isOn: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val shape = SlantedShape(slant = 10.dp)
    val sound = stringResource(R.string.sound)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = 52.dp, height = 48.dp) // Wider, and the title needs two lines on the test phone.
            .clip(shape)
            .background(if (isOn) Paper else Ink)
            .border(3.dp, if (isOn) Paper else Muted, shape)
            .toggleable(value = isOn, role = Role.Switch, onValueChange = onChange)
            .semantics { contentDescription = sound },
    ) {
        Icon(
            painter = painterResource(if (isOn) R.drawable.ic_sound_on else R.drawable.ic_sound_off),
            contentDescription = null, // The switch around it has the name.
            tint = if (isOn) Ink else Muted,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ExerciseCards(chosen: Exercise, onChoose: (Exercise) -> Unit) {
    val color = LocalHeroColors.current.base
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp), // They lean, so they look further apart.
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { climbingBand(color) }
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 52.dp)
            .selectableGroup(),
    ) {
        for (exercise in Exercise.entries) {
            ExerciseCard(
                exercise = exercise,
                isChosen = exercise == chosen,
                onClick = { onChoose(exercise) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: Exercise,
    isChosen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hero = LocalHeroColors.current
    val shape = SlantedShape(slant = 24.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(shape)
            .background(if (isChosen) Paper else Ink)
            .border(4.dp, Ink, shape)
            // Screen readers say "selected", which others see from the color.
            .selectable(selected = isChosen, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Icon(
            painter = painterResource(exercise.icon),
            contentDescription = null, // The name is below it.
            tint = if (isChosen) hero.base else hero.light,
            // A bit to the right, and the name a bit to the left, because the card leans.
            modifier = Modifier
                .padding(start = 12.dp)
                .size(60.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(exercise.label),
            color = if (isChosen) Ink else Paper,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(end = 12.dp),
        )
    }
}

@Composable
private fun PhonePlace(hero: Hero, exercise: Exercise) {
    Column(
        Modifier
            .fillMaxWidth()
            .drawBehind { climbingBand(Paper) }
            .padding(start = 24.dp, end = 24.dp, bottom = 44.dp),
    ) {
        Text(
            text = stringResource(R.string.set_up_place_title),
            color = Ink,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        PhonePlacePicture(hero, exercise, Modifier.fillMaxWidth())
    }
}

/** The picture in words, one step at a time. */
@Composable
private fun Steps(exercise: Exercise) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { climbingBand(Ink) }
            .padding(horizontal = 24.dp),
    ) {
        exercise.steps.forEachIndexed { index, step ->
            Row {
                Text(
                    text = "${index + 1}",
                    color = LocalHeroColors.current.light,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .width(24.dp)
                        .alignByBaseline(),
                )
                Text(
                    text = stringResource(step),
                    color = Paper,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
    }
}

@get:DrawableRes
private val Exercise.icon: Int
    get() = when (this) {
        Exercise.Squats -> R.drawable.ic_legs
        Exercise.PushUps -> R.drawable.ic_arms
    }

@get:StringRes
private val Exercise.label: Int
    get() = when (this) {
        Exercise.Squats -> R.string.exercise_squats
        Exercise.PushUps -> R.string.exercise_push_ups
    }

private val Exercise.steps: List<Int>
    get() = when (this) {
        Exercise.Squats -> listOf(R.string.squats_step_1, R.string.squats_step_2, R.string.squats_step_3)
        Exercise.PushUps -> listOf(R.string.push_ups_step_1, R.string.push_ups_step_2, R.string.push_ups_step_3)
    }

/**
 * A background whose edges climb to the right. On the right it starts above its own place,
 * over the end of the band before it, so there is never a gap between two bands.
 */
private fun DrawScope.climbingBand(color: Color) {
    val climb = 36.dp.toPx()
    val path = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width, -climb)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, color)
}

// The test phone is 832 high, and its system bars take about 75 of that.
@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun SquatsPreview() = PreviewSetUp(Exercise.Squats)

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun PushUpsPreview() = PreviewSetUp(Exercise.PushUps, Hero.Female, isSoundOn = false)

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.5f)
@Composable
private fun SmallScreenBigTextPreview() = PreviewSetUp(Exercise.PushUps)

@Composable
private fun PreviewSetUp(exercise: Exercise, hero: Hero = Hero.Male, isSoundOn: Boolean = true) {
    RepRaidTheme(hero.colors) {
        SetUpScreen(
            hero = hero,
            exercise = exercise,
            onChoose = {},
            isSoundOn = isSoundOn,
            onSoundChange = {},
            onOpenCamera = {},
        )
    }
}
