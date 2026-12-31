package com.dhafer.repraid.sound

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.ui.SlantedShape
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.Muted
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** Turns the sound, the music and the vibration on and off, each on its own. It works in the middle of a fight too. */
@Composable
fun EffectSwitches(settings: EffectSettings, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SoundSwitch(settings)
        MusicSwitch(settings)
        EffectSwitch(
            name = stringResource(R.string.vibration),
            icon = if (settings.isVibrationOn) R.drawable.ic_vibration_on else R.drawable.ic_vibration_off,
            isOn = settings.isVibrationOn,
            onChange = { settings.isVibrationOn = it },
        )
    }
}

/** For all sounds but the music, on every screen. */
@Composable
fun SoundSwitch(settings: EffectSettings, modifier: Modifier = Modifier) {
    EffectSwitch(
        name = stringResource(R.string.sound),
        icon = if (settings.isSoundOn) R.drawable.ic_sound_on else R.drawable.ic_sound_off,
        isOn = settings.isSoundOn,
        onChange = { settings.isSoundOn = it },
        modifier = modifier,
    )
}

/** For the music, on every screen. */
@Composable
fun MusicSwitch(settings: EffectSettings, modifier: Modifier = Modifier) {
    EffectSwitch(
        name = stringResource(R.string.music),
        icon = if (settings.isMusicOn) R.drawable.ic_music_on else R.drawable.ic_music_off,
        isOn = settings.isMusicOn,
        onChange = { settings.isMusicOn = it },
        modifier = modifier,
    )
}

/** White is on, like the chosen exercise on the set up screen. */
@Composable
private fun EffectSwitch(
    name: String,
    @DrawableRes icon: Int,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sounds = LocalGameSounds.current
    val shape = SlantedShape(slant = 10.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = 60.dp, height = 52.dp)
            .clip(shape)
            .background(if (isOn) Ink else Muted)
            .toggleable(
                value = isOn,
                role = Role.Switch,
                onValueChange = {
                    onChange(it)
                    sounds.play(GameSound.Tap) // After the change: turning the sound on beeps, turning it off doesn't.
                },
            )
            .semantics { contentDescription = name }
            .padding(3.dp) // What stays visible around the inner slab is the outline.
            .background(if (isOn) Paper else Ink, shape),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null, // The switch around it has the name.
            tint = if (isOn) Ink else Muted,
            modifier = Modifier.size(30.dp),
        )
    }
}

@Preview
@Composable
private fun EffectSwitchesPreview() {
    RepRaidTheme { EffectSwitches(EffectSettings(LocalContext.current)) }
}
