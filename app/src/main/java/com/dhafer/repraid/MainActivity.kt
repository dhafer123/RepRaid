package com.dhafer.repraid

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dhafer.repraid.camera.CameraPermissionGate
import com.dhafer.repraid.camera.CameraScreen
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
            RepRaidTheme {
                CameraPermissionGate {
                    CameraScreen()
                }
            }
        }
    }
}
