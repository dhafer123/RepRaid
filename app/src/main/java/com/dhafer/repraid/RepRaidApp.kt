package com.dhafer.repraid

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.dhafer.repraid.camera.CameraViewModel
import com.dhafer.repraid.card.VictoryCardScreen
import com.dhafer.repraid.fight.VERSUS_CLOSED_MS
import com.dhafer.repraid.fight.VersusIntro
import com.dhafer.repraid.fight.VersusScreen
import com.dhafer.repraid.fight.rememberVersusIntro
import com.dhafer.repraid.hero.ChooseHeroScreen
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.history.PastFightsScreen
import com.dhafer.repraid.home.HomeScreen
import com.dhafer.repraid.levels.Levels
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.setup.SetUpScreen
import com.dhafer.repraid.sound.GameSound
import com.dhafer.repraid.sound.LocalGameSounds
import com.dhafer.repraid.sound.LocalMusic
import com.dhafer.repraid.sound.Track
import com.dhafer.repraid.ui.GlideBetween
import com.dhafer.repraid.ui.GlidingScreen
import com.dhafer.repraid.ui.KeepOldScreen
import com.dhafer.repraid.ui.WipedAway
import com.dhafer.repraid.ui.glideAway
import com.dhafer.repraid.ui.glideOver
import com.dhafer.repraid.ui.theme.RepRaidTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.serialization.Serializable

/** The victory notes, and a moment of silence after them. */
private const val VICTORY_NOTES_MS = 2_000L

// The places in the app. Android saves the list of open ones, so they have to be serializable.

@Serializable
data object HomeKey : NavKey

@Serializable
data object BossesKey : NavKey

@Serializable
data object PastFightsKey : NavKey

@Serializable
data class SetUpKey(val bossId: String) : NavKey

/** The camera with the fight, up to the victory. */
@Serializable
data class FightKey(val bossId: String, val exercise: Exercise) : NavKey

/** The picture of a won [fight]. */
@Serializable
data class VictoryCardKey(val fight: FinishedFight) : NavKey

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
    /** After a won fight: opens its victory card. */
    val onMakeCard: (FinishedFight) -> Unit,
    /** True when the boss is beaten, false when a new fight begins. */
    val onWonChange: (Boolean) -> Unit,
)

/**
 * On the first launch the player chooses a hero, and everything after that has the hero's colors.
 * [fight] is what comes after "Let's go!" and the versus intro. Tests pass their own, and their own [bosses].
 */
@Composable
fun RepRaidApp(
    heroStore: HeroStore,
    levels: Flow<Levels>,
    fights: Flow<Result<List<FinishedFight>>>,
    bosses: List<ListedBoss> = AllBosses,
    fight: @Composable (FightVisit) -> Unit = {
        CameraScreen(
            viewModel = hiltViewModel<CameraViewModel, CameraViewModel.Factory> { factory ->
                factory.create(it.opponent, it.exercise)
            },
            hero = it.hero,
            onBack = it.onBack,
            onHome = it.onHome,
            onMakeCard = it.onMakeCard,
            isCovered = it.isCovered,
            onFightAgain = it.onFightAgain,
            onWonChange = it.onWonChange,
        )
    },
) {
    var chosenHero by remember { mutableStateOf(heroStore.hero) }
    // Collected here, so that home already has the new level when the player comes back from a fight.
    val newestLevels by levels.collectAsStateWithLifecycle(initialValue = null)

    GlideBetween(chosenHero) { hero ->
        when (hero) {
            null -> ChooseHeroScreen(
                onContinue = {
                    heroStore.hero = it
                    chosenHero = it
                },
            )
            else -> RepRaidTheme(hero.colors) { Screens(hero, newestLevels, fights, bosses, fight) }
        }
    }
}

/** Home, and everything the player can open from there. */
@Composable
private fun Screens(
    hero: Hero,
    levels: Levels?,
    fights: Flow<Result<List<FinishedFight>>>,
    bosses: List<ListedBoss>,
    fight: @Composable (FightVisit) -> Unit,
) {
    val backStack = rememberNavBackStack(HomeKey)
    // Kept here and not on the set up screen, so the next fight starts with the same exercise.
    var exercise by rememberSaveable { mutableStateOf(Exercise.Squats) }

    NavigationSounds(backStack)
    MenuMusic(backStack)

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
                        levels = levels,
                        onFight = { backStack.open(SetUpKey(opponent.id), from = key) },
                        onAllBosses = { backStack.open(BossesKey, from = key) },
                        onPastFights = { backStack.open(PastFightsKey, from = key) },
                    )
                }
            }
            entry<PastFightsKey> { key ->
                val newestFights by fights.collectAsStateWithLifecycle(initialValue = null)
                Glide(key, backStack) { PastFightsScreen(newestFights, bosses) }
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
                var isWon by rememberSaveable { mutableStateOf(false) }
                if (key in backStack) FightMusic(intro, isWon)
                with(LocalNavAnimatedContentScope.current) {
                    KeepOldScreen(VERSUS_CLOSED_MS + 100) // The set up, until the intro is in front of it.
                    WipedAway(isClosed = key !in backStack, isCovered = key.isCovered(backStack)) {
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
                                    onMakeCard = { backStack.open(VictoryCardKey(it), from = key) },
                                    onWonChange = { isWon = it },
                                ),
                            )
                        }
                        VersusScreen(intro, hero, opponent.sprites)
                    }
                }
            }
            entry<VictoryCardKey> { key ->
                Glide(key, backStack) {
                    VictoryCardScreen(hero, bosses.opponent(key.fight.bossId).sprites, key.fight)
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

/** The calm music is on all screens but the fight, which has [FightMusic]. */
@Composable
private fun MenuMusic(backStack: NavBackStack<NavKey>) {
    val music = LocalMusic.current ?: return
    LaunchedEffect(backStack, music) {
        snapshotFlow { backStack.lastOrNull() is FightKey }.filter { !it }.collect { music.track = Track.Menu }
    }
}

/** Silence until the clash, then the fight. After the last punch the victory has its own notes, and then it is calm again. */
@Composable
private fun FightMusic(intro: VersusIntro, isWon: Boolean) {
    val music = LocalMusic.current ?: return
    var isCalm by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isWon) {
        if (isWon) delay(VICTORY_NOTES_MS)
        isCalm = isWon
    }
    LaunchedEffect(intro, isWon, isCalm, music) {
        snapshotFlow { intro.isBeforeClash }.collect { isBeforeClash ->
            music.track = when {
                isBeforeClash -> null
                !isWon -> Track.Fight
                isCalm -> Track.Menu
                else -> null
            }
        }
    }
}

@Composable
private fun Glide(key: NavKey, backStack: NavBackStack<NavKey>, screen: @Composable () -> Unit) {
    LocalNavAnimatedContentScope.current.GlidingScreen(key.isCovered(backStack), screen)
}

/** Whether another screen was opened on top of this one. */
private fun NavKey.isCovered(backStack: NavBackStack<NavKey>) = this in backStack && this != backStack.last()

/** Opens [next]. A quick second tap does nothing, because then [from] isn't the newest screen anymore. */
private fun NavBackStack<NavKey>.open(next: NavKey, from: NavKey) {
    if (lastOrNull() == from) add(next)
}

/** Closes everything but the first screen. */
private fun NavBackStack<NavKey>.goHome() {
    while (size > 1) removeAt(lastIndex)
}
