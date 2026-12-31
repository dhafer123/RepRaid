package com.dhafer.repraid

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.dhafer.repraid.camera.CameraPermissionGate
import com.dhafer.repraid.sound.WithGameSounds
import com.dhafer.repraid.sound.WithMusic
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.rememberEntrance
import com.dhafer.repraid.ui.theme.RepRaidTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app has one look, so the system bar icons are always light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            // The first screen after the launch glides in too, whichever that is.
            CompositionLocalProvider(LocalEntrance provides rememberEntrance()) {
                RepRaidTheme {
                    WithGameSounds {
                        WithMusic {
                            CameraPermissionGate {
                                RepRaidApp()
                            }
                        }
                    }
                }
            }
        }
    }
}
