package com.dhafer.repraid

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.dhafer.repraid.hero.ChooseHeroScreen
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.home.HomeScreen
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.setup.SetUpScreen
import com.dhafer.repraid.ui.GlideBetween
import com.dhafer.repraid.ui.GlidingScreen
import com.dhafer.repraid.ui.WipedAway
import com.dhafer.repraid.ui.glideAway
import com.dhafer.repraid.ui.glideOver
import com.dhafer.repraid.ui.theme.RepRaidTheme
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
    /** Back to the set up. */
    val onBack: () -> Unit,
    val onHome: () -> Unit,
)

/**
 * On the first launch the player chooses a hero, and everything after that has the hero's colors.
 * [fight] is what "Open camera" shows. Tests pass their own, and their own [bosses].
 */
@Composable
fun RepRaidApp(
    bosses: List<ListedBoss> = AllBosses,
    fight: @Composable (FightVisit) -> Unit = {
        CameraScreen(cameraViewModel(it.opponent, it.exercise), it.hero, it.onBack, it.onHome)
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
                        onOpenCamera = { backStack.open(FightKey(key.bossId, exercise), from = key) },
                    )
                }
            }
            entry<FightKey> { key ->
                LocalNavAnimatedContentScope.current.WipedAway(isClosed = key !in backStack) {
                    fight(
                        FightVisit(
                            hero = hero,
                            opponent = bosses.opponent(key.bossId),
                            exercise = key.exercise,
                            onBack = { backStack.remove(key) },
                            onHome = backStack::goHome,
                        ),
                    )
                }
            }
        },
    )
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
