package com.dhafer.repraid

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.dhafer.repraid.camera.CameraScreen
import com.dhafer.repraid.camera.cameraViewModel
import com.dhafer.repraid.fight.SoundStore
import com.dhafer.repraid.hero.ChooseHeroScreen
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.setup.SetUpScreen
import com.dhafer.repraid.ui.theme.RepRaidTheme

/**
 * On the first launch the player chooses a hero, and everything after that has the hero's colors.
 * [camera] is what "Open camera" shows. Tests pass their own.
 */
@Composable
fun RepRaidApp(
    camera: @Composable (Hero, Exercise, onBack: () -> Unit) -> Unit = { hero, exercise, onBack ->
        CameraScreen(cameraViewModel(exercise), hero, onBack)
    },
) {
    val context = LocalContext.current
    val store = remember { HeroStore(context) }
    var chosenHero by remember { mutableStateOf(store.hero) }

    when (val hero = chosenHero) {
        null -> ChooseHeroScreen(
            onContinue = {
                store.hero = it
                chosenHero = it
            },
        )
        else -> RepRaidTheme(hero.colors) { SetUpAndCamera(hero, camera) }
    }
}

/** First the set up, then the camera. Real navigation comes with the home screen (6.1). */
@Composable
private fun SetUpAndCamera(hero: Hero, camera: @Composable (Hero, Exercise, onBack: () -> Unit) -> Unit) {
    var exercise by rememberSaveable { mutableStateOf(Exercise.Squats) }
    var isCameraOpen by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val soundStore = remember { SoundStore(context) }
    var isSoundOn by remember { mutableStateOf(soundStore.isOn) }
    val closeCamera = { isCameraOpen = false }

    if (isCameraOpen) {
        BackHandler(onBack = closeCamera)
        // Normally a view model lives as long as the activity. In here it lives as long as the camera screen,
        // so each visit starts a new set, and turning the phone still keeps the old one.
        CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
            camera(hero, exercise, closeCamera)
        }
    } else {
        SetUpScreen(
            hero = hero,
            exercise = exercise,
            onChoose = { exercise = it },
            isSoundOn = isSoundOn,
            onSoundChange = {
                soundStore.isOn = it
                isSoundOn = it
            },
            onOpenCamera = { isCameraOpen = true },
        )
    }
}
