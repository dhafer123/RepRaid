package com.dhafer.repraid.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.ui.GlideBetween
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** What the player has answered so far. */
enum class PermissionStep {
    /** Not asked yet. */
    Ask,

    /** Said no, but Android still lets the app ask again. */
    Refused,

    /** Android no longer shows the question. Only the phone's settings can help. */
    Blocked,
}

/** Shows [content] once the camera is allowed, and the permission screen until then. */
@Composable
fun CameraPermissionGate(heroStore: HeroStore, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var allowed by remember { mutableStateOf(context.isCameraAllowed()) }
    var step by rememberSaveable { mutableStateOf(PermissionStep.Ask) }

    // The answer can change while the app is in the background, so look again on every return.
    LifecycleResumeEffect(Unit) {
        allowed = context.isCameraAllowed()
        onPauseOrDispose { }
    }

    val question = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        allowed = granted
        if (!granted) {
            // Android's name for "the player said no once, and you may ask one more time".
            val canAskAgain =
                activity?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true
            step = if (canAskAgain) PermissionStep.Refused else PermissionStep.Blocked
        }
    }
    val settings = rememberLauncherForActivityResult(StartActivityForResult()) {
        // In the settings the player may have picked "Ask every time", so ask.
        // If the camera is still blocked, Android answers no without showing anything.
        if (!context.isCameraAllowed()) question.launch(Manifest.permission.CAMERA)
    }

    GlideBetween(allowed) { isAllowed ->
        if (isAllowed) {
            content()
        } else {
            // Null on the first launch. Later the camera can be taken away again, and then the player has a hero.
            val hero = remember { heroStore.hero }
            RepRaidTheme(hero?.colors ?: LocalHeroColors.current) {
                CameraPermissionScreen(
                    step = step,
                    hero = hero,
                    onAllow = { question.launch(Manifest.permission.CAMERA) },
                    onNotNow = { step = PermissionStep.Refused },
                    onOpenSettings = { settings.launch(appSettingsIntent(context)) },
                )
            }
        }
    }
}

private fun Context.isCameraAllowed(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

/** Opens this app's own page in the phone's settings. */
private fun appSettingsIntent(context: Context) = Intent(
    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    Uri.fromParts("package", context.packageName, null),
)
