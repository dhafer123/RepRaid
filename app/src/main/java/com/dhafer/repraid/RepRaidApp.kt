package com.dhafer.repraid

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.dhafer.repraid.camera.CameraScreen
import com.dhafer.repraid.camera.cameraViewModel
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.setup.SetUpScreen

/**
 * First the set up, then the camera. Real navigation comes with the home screen (6.1).
 * [camera] is what "Open camera" shows. Tests pass their own.
 */
@Composable
fun RepRaidApp(
    camera: @Composable (Exercise, onBack: () -> Unit) -> Unit = { exercise, onBack ->
        CameraScreen(cameraViewModel(exercise), onBack)
    },
) {
    var exercise by rememberSaveable { mutableStateOf(Exercise.Squats) }
    var isCameraOpen by rememberSaveable { mutableStateOf(false) }
    val closeCamera = { isCameraOpen = false }

    if (isCameraOpen) {
        BackHandler(onBack = closeCamera)
        // Normally a view model lives as long as the activity. In here it lives as long as the camera screen,
        // so each visit starts a new set, and turning the phone still keeps the old one.
        CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
            camera(exercise, closeCamera)
        }
    } else {
        SetUpScreen(
            exercise = exercise,
            onChoose = { exercise = it },
            onOpenCamera = { isCameraOpen = true },
        )
    }
}
