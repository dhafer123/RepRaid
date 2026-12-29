package com.dhafer.repraid.camera

import android.content.Context
import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.asFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * One picture from the camera, upright and not mirrored.
 * [timeMs] only goes up, and has nothing to do with the time of day.
 */
class CameraFrame(val picture: Bitmap, val timeMs: Long) {
    /** The width divided by the height. */
    val ratio: Float get() = picture.width.toFloat() / picture.height
}

/** The front camera. An interface, so tests can use a fake one. */
interface FrontCamera {
    /**
     * Runs the camera for as long as the flow is collected, and reports how it is doing.
     * [onSurfaceRequest] gets the surface the camera wants to draw on.
     * [onFrame] gets every picture, on a background thread. It must return quickly.
     */
    fun run(
        owner: LifecycleOwner,
        onSurfaceRequest: (SurfaceRequest) -> Unit,
        onFrame: (CameraFrame) -> Unit,
    ): Flow<CameraState>
}

/** The phone's real camera. */
class CameraXFrontCamera(private val context: Context) : FrontCamera {

    override fun run(
        owner: LifecycleOwner,
        onSurfaceRequest: (SurfaceRequest) -> Unit,
        onFrame: (CameraFrame) -> Unit,
    ): Flow<CameraState> = flow {
        val provider = ProcessCameraProvider.awaitInstance(context)
        // The same shape as the small copy below. Otherwise they show a different part of the room,
        // and the skeleton doesn't fit the player.
        val sameShape = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
        val preview = Preview.Builder().setResolutionSelector(sameShape).build()
        preview.setSurfaceProvider { request -> onSurfaceRequest(request) }
        // A second, smaller copy of the picture (640 x 480), for finding the body.
        val analysis = ImageAnalysis.Builder()
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .setOutputImageRotationEnabled(true) // The sensor sits sideways in the phone.
            .build()
        analysis.setAnalyzer(Dispatchers.Default.limitedParallelism(1).asExecutor()) { image ->
            // The camera sends the next picture only after this one is closed, and "use" closes it.
            image.use { onFrame(CameraFrame(it.toBitmap(), it.imageInfo.timestamp / 1_000_000)) }
        }
        try {
            // Tied to the owner: CameraX closes the camera when the app is left, and opens it on return.
            val camera = provider.bindToLifecycle(
                owner,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                preview,
                analysis,
            )
            emitAll(camera.cameraInfo.cameraState.asFlow())
        } finally {
            provider.unbind(preview, analysis)
            analysis.clearAnalyzer()
        }
    }
}
