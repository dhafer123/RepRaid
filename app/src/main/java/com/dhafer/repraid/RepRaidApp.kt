package com.dhafer.repraid

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.dhafer.repraid.bosses.AllBosses
import com.dhafer.repraid.bosses.BossesScreen
import com.dhafer.repraid.bosses.ListedBoss
import com.dhafer.repraid.bosses.Opponent
import com.dhafer.repraid.bosses.opponent
import com.dhafer.repraid.camera.CameraScreen
import com.dhafer.repraid.camera.cameraViewModel
import com.dhafer.repraid.fight.VERSUS_CLOSED_MS
import com.dhafer.repraid.fight.VersusScreen
import com.dhafer.repraid.fight.rememberVersusIntro
import com.dhafer.repraid.hero.ChooseHeroScreen
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.home.HomeScreen
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.setup.SetUpScreen
import com.dhafer.repraid.sound.GameSound
import com.dhafer.repraid.sound.LocalGameSounds
import com.dhafer.repraid.ui.GlideBetween
import com.dhafer.repraid.ui.GlidingScreen
import com.dhafer.repraid.ui.KeepOldScreen
import com.dhafer.repraid.ui.WipedAway
import com.dhafer.repraid.ui.glideAway
import com.dhafer.repraid.ui.glideOver
import com.dhafer.repraid.ui.theme.RepRaidTheme
import kotlinx.coroutines.flow.drop
import kotlinx.serialization.Serializable

// The places in the app. Android saves the list of open ones, so they have to be serializable.

@Serializable
data object HomeKey : NavKey

@Serializable
data object BossesKey : NavKey

@Serializable
data class SetUpKey(val bossId: String) : NavKey

/** The camera with the fight, up to the victory. */
@Serializable
data class FightKey(val bossId: String, val exercise: Exercise) : NavKey

/** What a fight needs from the app. */
class FightVisit(
    val hero: Hero,
    val opponent: Opponent,
    val exercise: Exercise,
    /** The versus intro is in front of the fight, and nothing of it can be seen. */
    val isCovered: Boolean,
    /** Back to the set up. */
    val onBack: () -> Unit,
    /** After a won fight: the intro plays again, and [isCovered] says when to start over behind it. */
    val onFightAgain: () -> Unit,
    val onHome: () -> Unit,
)

/**
 * On the first launch the player chooses a hero, and everything after that has the hero's colors.
 * [fight] is what comes after "Let's go!" and the versus intro. Tests pass their own, and their own [bosses].
 */
@Composable
fun RepRaidApp(
    bosses: List<ListedBoss> = AllBosses,
    fight: @Composable (FightVisit) -> Unit = {
        CameraScreen(
            viewModel = cameraViewModel(it.opponent, it.exercise),
            hero = it.hero,
            onBack = it.onBack,
            onHome = it.onHome,
            isCovered = it.isCovered,
            onFightAgain = it.onFightAgain,
        )
    },
) {
    val context = LocalContext.current
    val store = remember { HeroStore(context) }
    var chosenHero by remember { mutableStateOf(store.hero) }

    GlideBetween(chosenHero) { hero ->
        when (hero) {
            null -> ChooseHeroScreen(
                onContinue = {
                    store.hero = it
                    chosenHero = it
                },
            )
            else -> RepRaidTheme(hero.colors) { Screens(hero, bosses, fight) }
        }
    }
}

/** Home, and everything the player can open from there. */
@Composable
private fun Screens(hero: Hero, bosses: List<ListedBoss>, fight: @Composable (FightVisit) -> Unit) {
    val backStack = rememberNavBackStack(HomeKey)
    // Kept here and not on the set up screen, so the next fight starts with the same exercise.
    var exercise by rememberSaveable { mutableStateOf(Exercise.Squats) }

    NavigationSounds(backStack)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            // A view model lives as long as its screen is open. So each fight is a new one,
            // and turning the phone keeps the old one.
            rememberViewModelStoreNavEntryDecorator(),
        ),
        transitionSpec = { glideOver() },
        popTransitionSpec = { glideAway() },
        predictivePopTransitionSpec = { glideAway() }, // Follows the finger.
        entryProvider = entryProvider {
            entry<HomeKey> { key ->
                val opponent = bosses.opponent() // The first one, until the app knows who is beaten (7).
                Glide(key, backStack) {
                    HomeScreen(
                        hero = hero,
                        opponent = opponent,
                        onFight = { backStack.open(SetUpKey(opponent.id), from = key) },
                        onAllBosses = { backStack.open(BossesKey, from = key) },
                    )
                }
            }
            entry<BossesKey> { key ->
                Glide(key, backStack) {
                    BossesScreen(bosses, onFight = { backStack.open(SetUpKey(it.id), from = key) })
                }
            }
            entry<SetUpKey> { key ->
                Glide(key, backStack) {
                    SetUpScreen(
                        hero = hero,
                        exercise = exercise,
                        onChoose = { exercise = it },
                        onGo = { backStack.open(FightKey(key.bossId, exercise), from = key) },
                    )
                }
            }
            entry<FightKey> { key ->
                val opponent = bosses.opponent(key.bossId)
                val intro = rememberVersusIntro()
                with(LocalNavAnimatedContentScope.current) {
                    KeepOldScreen(VERSUS_CLOSED_MS + 100) // The set up, until the intro is in front of it.
                    WipedAway(isClosed = key !in backStack) {
                        if (intro.canCameraStart) {
                            fight(
                                FightVisit(
                                    hero = hero,
                                    opponent = opponent,
                                    exercise = key.exercise,
                                    isCovered = intro.isCovering,
                                    onBack = { backStack.remove(key) },
                                    onFightAgain = intro::playAgain,
                                    onHome = backStack::goHome,
                                ),
                            )
                        }
                        VersusScreen(intro, hero, opponent.sprites)
                    }
                }
            }
        },
    )
}

/** One sound for each change of the screen, whether a button, the phone's back button or a gesture caused it. */
@Composable
private fun NavigationSounds(backStack: NavBackStack<NavKey>) {
    val sounds = LocalGameSounds.current
    LaunchedEffect(backStack, sounds) {
        var before = backStack.size
        snapshotFlow { backStack.toList() }.drop(1).collect { screens ->
            when {
                screens.size < before -> sounds.play(GameSound.Back)
                screens.last() !is FightKey -> sounds.play(GameSound.Forward) // The versus intro has its own.
            }
            before = screens.size
        }
    }
}

@Composable
private fun Glide(key: NavKey, backStack: NavBackStack<NavKey>, screen: @Composable () -> Unit) {
    val isCovered = key in backStack && key != backStack.last()
    LocalNavAnimatedContentScope.current.GlidingScreen(isCovered, screen)
}

/** Opens [next]. A quick second tap does nothing, because then [from] isn't the newest screen anymore. */
private fun NavBackStack<NavKey>.open(next: NavKey, from: NavKey) {
    if (lastOrNull() == from) add(next)
}

/** Closes everything but the first screen. */
private fun NavBackStack<NavKey>.goHome() {
    while (size > 1) removeAt(lastIndex)
}
