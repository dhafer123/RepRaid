package com.dhafer.repraid.camera

import android.graphics.Bitmap
import androidx.camera.core.CameraState
import androidx.camera.core.SurfaceRequest
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** A camera the tests control. */
class FakeFrontCamera(private val failure: Exception? = null) : FrontCamera {
    val state = MutableStateFlow(CameraState.create(CameraState.Type.OPEN))

    /** How many times the camera is running right now. More than 1 is a bug. */
    var running = 0
        private set
    var starts = 0
        private set

    private var sendFrame: (CameraFrame) -> Unit = {}

    override fun run(
        owner: LifecycleOwner,
        onSurfaceRequest: (SurfaceRequest) -> Unit,
        onFrame: (CameraFrame) -> Unit,
    ): Flow<CameraState> = flow {
        failure?.let { throw it }
        running++
        starts++
        sendFrame = onFrame
        try {
            emitAll(state)
        } finally {
            running--
        }
    }

    /** Takes a picture at [timeMs]. */
    fun takePicture(timeMs: Long) =
        sendFrame(CameraFrame(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888), timeMs))

    fun takenByAnotherApp() {
        val error = CameraState.StateError.create(CameraState.ERROR_CAMERA_IN_USE)
        state.value = CameraState.create(CameraState.Type.PENDING_OPEN, error)
    }

    fun open() {
        state.value = CameraState.create(CameraState.Type.OPEN)
    }
}
