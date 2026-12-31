package com.dhafer.repraid.welcome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.dhafer.repraid.camera.isCameraAllowed
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.ui.GlideBetween

/**
 * Greets new players before [content]. Somebody who allowed the camera or chose a hero isn't new anymore,
 * so there is nothing else to remember. Until then, the greeting is there again after each launch.
 */
@Composable
fun WelcomeGate(heroStore: HeroStore, content: @Composable () -> Unit) {
    val context = LocalContext.current
    var isWelcomed by rememberSaveable { mutableStateOf(heroStore.hero != null || context.isCameraAllowed()) }

    GlideBetween(isWelcomed) { welcomed ->
        if (welcomed) content() else WelcomeScreen(onStart = { isWelcomed = true })
    }
}
