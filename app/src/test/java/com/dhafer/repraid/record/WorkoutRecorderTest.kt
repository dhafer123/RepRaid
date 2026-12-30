package com.dhafer.repraid.record

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.BodyPoint
import com.dhafer.repraid.pose.LEFT_KNEE
import com.dhafer.repraid.pose.RIGHT_KNEE
import com.dhafer.repraid.pose.bodyAt
import com.dhafer.repraid.pose.with
import com.dhafer.repraid.reps.Exercise
import java.io.File
import java.time.LocalDateTime
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutRecorderTest {

    @get:Rule
    val temporary = TemporaryFolder()

    private val folder by lazy { File(temporary.root, "workouts") }
    private val fileName = "squats-2026-12-29-200503.csv"

    private fun TestScope.recorder(folder: File = this@WorkoutRecorderTest.folder) = WorkoutRecorder(
        folder = folder,
        dispatcher = UnconfinedTestDispatcher(testScheduler),
        now = { LocalDateTime.of(2026, 12, 29, 20, 5, 3) },
    )

    private fun saved() = readWorkout(File(folder, fileName).readText())

    @Test
    fun `a recording can be read back, to the millimeter`() = runTest {
        val points = List(33) { BodyPoint(0.12345f, 0.9f, -0.61251f, it / 100f, -1.5f, visibility = 0.98765f) }
        val rounded = List(33) { BodyPoint(0.123f, 0.9f, -0.613f, it / 100f, -1.5f, visibility = 0.988f) }
        val recorder = recorder()

        recorder.start(this, Exercise.Squats)
        recorder.add(timeMs = 90_000, Body(90_000, points, pictureRatio = 0.75f))
        recorder.add(timeMs = 90_045, body = null)
        recorder.stop()

        // The time starts at 0, not at the camera's own time.
        val expected = listOf(
            WorkoutPicture(0, Body(0, rounded, pictureRatio = 0.75f)),
            WorkoutPicture(45, body = null),
        )
        assertEquals(expected, saved())
    }

    @Test
    fun `the state follows the recording and sums it up`() = runTest {
        val recorder = recorder()
        assertEquals(RecorderState.Ready, recorder.state.value)

        recorder.start(this, Exercise.Squats)
        assertEquals(RecorderState.Recording(seconds = 0), recorder.state.value)

        // 4 seconds at 20 per second. The legs are hidden in the last quarter.
        for (picture in 0..80) {
            recorder.add(picture * 50L, bodyAt(visibility = if (picture <= 60) 1f else 0.2f))
        }
        assertEquals(RecorderState.Recording(seconds = 4), recorder.state.value)

        recorder.stop()
        assertEquals(
            RecorderState.Saved(fileName, seconds = 4, picturesPerSecond = 20, exercise = Exercise.Squats, seenPercent = 75),
            recorder.state.value,
        )
    }

    @Test
    fun `push-ups get their own file name, and the arms count as seen`() = runTest {
        val recorder = recorder()
        val legsHidden = bodyAt().with(LEFT_KNEE, RIGHT_KNEE) { it.copy(visibility = 0.1f) }

        recorder.start(this, Exercise.PushUps)
        for (picture in 0..20) recorder.add(picture * 50L, legsHidden)
        recorder.stop()

        val saved = recorder.state.value as RecorderState.Saved
        assertEquals("push-ups-2026-12-29-200503.csv", saved.fileName)
        assertEquals(100, saved.seenPercent)
    }

    @Test
    fun `only what happens between start and stop is saved`() = runTest {
        val recorder = recorder()

        recorder.add(timeMs = 0, bodyAt())
        recorder.start(this, Exercise.Squats)
        recorder.add(timeMs = 50, bodyAt())
        recorder.start(this, Exercise.Squats) // A second tap doesn't begin again.
        recorder.add(timeMs = 100, bodyAt())
        recorder.stop()
        recorder.add(timeMs = 150, bodyAt())

        assertEquals(listOf(0L, 50L), saved().map { it.timeMs })
    }

    @Test
    fun `a recording without pictures leaves no file`() = runTest {
        val recorder = recorder()
        recorder.start(this, Exercise.Squats)
        recorder.stop()

        assertEquals(RecorderState.Ready, recorder.state.value)
        assertEquals(emptyList<String>(), folder.list().orEmpty().toList())
    }

    @Test
    fun `leaving the app keeps the part that was recorded`() = runTest(UnconfinedTestDispatcher()) {
        val recorder = recorder()
        val screen = launch { recorder.start(this, Exercise.Squats) }
        recorder.add(timeMs = 0, bodyAt())
        screen.cancelAndJoin()

        assertEquals(1, saved().size)
    }

    @Test
    fun `a file that can't be written is reported, and the next try works`() = runTest {
        folder.writeText("A file where the folder should be")
        val recorder = recorder()
        recorder.start(this, Exercise.Squats)
        assertEquals(RecorderState.Failed, recorder.state.value)

        folder.delete()
        recorder.start(this, Exercise.Squats)
        recorder.add(timeMs = 0, bodyAt())
        recorder.stop()
        assertEquals(1, saved().size)
    }

    @Test
    fun `numbers are written with a point in every language`() {
        val language = Locale.getDefault()
        Locale.setDefault(Locale.FRANCE)
        try {
            val line = csvLine(timeMs = 5, bodyAt(pictureX = 0.25f))
            assertEquals("5,0.75,0.25,0.5,0.0,0.0,0.0,1.0", line.split(',').take(8).joinToString(","))
            assertEquals(CSV_HEADER.split(',').size, line.split(',').size)
        } finally {
            Locale.setDefault(language)
        }
    }
}
