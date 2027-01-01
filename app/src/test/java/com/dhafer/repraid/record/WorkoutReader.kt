package com.dhafer.repraid.record

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.BodyPoint

/** What the pose model found in one picture. [body] is null when nobody was in view. */
data class WorkoutPicture(val timeMs: Long, val body: Body?)

/**
 * Reads a recorded set from `resources/workouts`, so that tests can replay it. Each line is one picture: the time,
 * the shape of the picture and the 33 points. The app recorded them itself while it was made, and can't anymore.
 */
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
