package com.dhafer.repraid

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.mediapipe.tasks.core.logging.TasksStatsLoggerFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The app promises that it saves only fight results and sends nothing. Libraries can break that without a line of our code changing. */
@RunWith(AndroidJUnit4::class)
class PrivacyTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `the camera is the only permission besides vibration`() {
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        // AndroidX adds one that starts with our own name. It protects the app and gives access to nothing.
        val asked = info.requestedPermissions.orEmpty().filterNot { it.startsWith(context.packageName) }

        assertEquals(listOf(Manifest.permission.CAMERA, Manifest.permission.VIBRATE), asked)
    }

    @Test
    fun `MediaPipe's usage reports go nowhere`() {
        // The calls MediaPipe makes when the pose model starts, runs and closes.
        val logger = TasksStatsLoggerFactory.create(context, "PoseLandmarker", "VIDEO")
        logger.logSessionStart()
        logger.recordCpuInputArrival(0)
        logger.recordInvocationEnd(0)
        logger.logSessionEnd()

        // The real library keeps waiting reports in a database.
        assertEquals(emptyList<String>(), context.databaseList().toList())
    }
}
