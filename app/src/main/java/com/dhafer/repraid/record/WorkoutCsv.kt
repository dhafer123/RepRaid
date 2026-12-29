package com.dhafer.repraid.record

import com.dhafer.repraid.pose.Body
import kotlin.math.round

/** The number in front is the point's number in [Body.points]. */
internal val CSV_HEADER = buildString {
    append("timeMs,pictureRatio")
    repeat(33) { append(",$it.pictureX,$it.pictureY,$it.x,$it.y,$it.z,$it.visibility") }
}

/** One picture as a line of text. With nobody in view, the line has only the time. */
internal fun csvLine(timeMs: Long, body: Body?): String = buildString {
    append(timeMs)
    if (body == null) return@buildString
    append(',').append(body.pictureRatio)
    for (point in body.points) {
        append(',').append(short(point.pictureX))
        append(',').append(short(point.pictureY))
        append(',').append(short(point.x))
        append(',').append(short(point.y))
        append(',').append(short(point.z))
        append(',').append(short(point.visibility))
    }
}

/**
 * Three decimals: one millimeter in the room. The model is far less exact than that.
 * Not `"%.3f".format()`: it's slow, and on a French phone it writes a comma inside the number.
 */
private fun short(value: Float): Float = round(value * 1_000) / 1_000
