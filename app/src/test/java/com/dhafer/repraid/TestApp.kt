package com.dhafer.repraid

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.dhafer.repraid.bosses.AllBosses
import com.dhafer.repraid.bosses.ListedBoss
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.sound.EffectSettings
import com.dhafer.repraid.sound.GameSounds
import com.dhafer.repraid.sound.WithGameSounds

/** The app without Hilt, for tests that bring their own [fight]. The hero and the switches are really saved. */
@Composable
fun TestApp(
    bosses: List<ListedBoss> = AllBosses,
    sounds: GameSounds = GameSounds { },
    fight: @Composable (FightVisit) -> Unit,
) {
    val context = LocalContext.current
    WithGameSounds(remember { EffectSettings(context) }, sounds) {
        RepRaidApp(remember { HeroStore(context) }, bosses, fight)
    }
}
