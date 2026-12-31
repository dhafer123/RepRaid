package com.dhafer.repraid

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.dhafer.repraid.camera.CameraPermissionGate
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.history.FightHistory
import com.dhafer.repraid.sound.EffectSettings
import com.dhafer.repraid.sound.GameSounds
import com.dhafer.repraid.sound.WithGameSounds
import com.dhafer.repraid.sound.WithMusic
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.rememberEntrance
import com.dhafer.repraid.ui.theme.RepRaidTheme
import com.dhafer.repraid.welcome.WelcomeGate
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    // Android makes the activity, so Hilt can't use its constructor. It fills these in during super.onCreate.
    @Inject lateinit var heroStore: HeroStore
    @Inject lateinit var history: FightHistory
    @Inject lateinit var settings: EffectSettings
    @Inject lateinit var sounds: GameSounds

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
                    WithGameSounds(settings, sounds) {
                        WithMusic {
                            WelcomeGate(heroStore) {
                                CameraPermissionGate(heroStore) {
                                    RepRaidApp(heroStore, history.levels, history.readFights)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
