package com.dhafer.repraid

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.dhafer.repraid.bosses.AllBosses
import com.dhafer.repraid.bosses.ListedBoss
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.levels.Levels
import com.dhafer.repraid.sound.EffectSettings
import com.dhafer.repraid.sound.GameSounds
import com.dhafer.repraid.sound.WithGameSounds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** The app without Hilt, for tests that bring their own [fight]. The hero and the switches are really saved. */
@Composable
fun TestApp(
    bosses: List<ListedBoss> = AllBosses,
    sounds: GameSounds = GameSounds { },
    levels: Flow<Levels> = remember { MutableStateFlow(Levels()) },
    fights: Flow<Result<List<FinishedFight>>> = remember { MutableStateFlow(Result.success(emptyList())) },
    fight: @Composable (FightVisit) -> Unit,
) {
    val context = LocalContext.current
    WithGameSounds(remember { EffectSettings(context) }, sounds) {
        RepRaidApp(remember { HeroStore(context) }, levels, fights, bosses, fight)
    }
}
