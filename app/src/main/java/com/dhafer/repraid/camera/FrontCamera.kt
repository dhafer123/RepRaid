package com.dhafer.repraid.camera

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.asFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** The front camera. An interface, so tests can use a fake one. */
interface FrontCamera {
    /**
     * Runs the camera for as long as the flow is collected, and reports how it is doing.
     * [onSurfaceRequest] gets the surface the camera wants to draw on.
     */
    fun run(owner: LifecycleOwner, onSurfaceRequest: (SurfaceRequest) -> Unit): Flow<CameraState>
}

/** The phone's real camera. */
class CameraXFrontCamera(private val context: Context) : FrontCamera {

    override fun run(
        owner: LifecycleOwner,
        onSurfaceRequest: (SurfaceRequest) -> Unit,
    ): Flow<CameraState> = flow {
        val provider = ProcessCameraProvider.awaitInstance(context)
        val preview = Preview.Builder().build()
        preview.setSurfaceProvider { request -> onSurfaceRequest(request) }
        try {
            // Tied to the owner: CameraX closes the camera when the app is left, and opens it on return.
            val camera = provider.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, preview)
            emitAll(camera.cameraInfo.cameraState.asFlow())
        } finally {
            provider.unbind(preview)
        }
    }
}
