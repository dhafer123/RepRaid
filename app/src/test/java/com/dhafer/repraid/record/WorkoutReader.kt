package com.dhafer.repraid.record

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.BodyPoint

/** Reads back what [WorkoutRecorder] wrote. Only tests need it: they replay recorded sets. */
fun readWorkout(csv: String): List<WorkoutPicture> =
    csv.lineSequence().drop(1).filter { it.isNotBlank() }.map(::readPicture).toList()

private fun readPicture(line: String): WorkoutPicture {
    val cells = line.trim().split(',') // Git can add a \r at the end on Windows.
    val timeMs = cells.first().toLong()
    if (cells.size == 1) return WorkoutPicture(timeMs, body = null)
    val points = cells.drop(2).map { it.toFloat() }.chunked(6) { (pictureX, pictureY, x, y, z, visibility) ->
        BodyPoint(pictureX, pictureY, x, y, z, visibility)
    }
    return WorkoutPicture(timeMs, Body(timeMs, points, pictureRatio = cells[1].toFloat()))
}

private operator fun <T> List<T>.component6(): T = this[5]
