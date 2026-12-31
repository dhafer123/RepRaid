package com.dhafer.repraid.card

import android.content.ContentResolver
import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.dhafer.repraid.history.FinishedFight
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The album in the gallery. */
const val CARD_ALBUM = "Rep Raid"

const val CARD_FILE_TYPE = "image/png"

/** Like "Rep-Raid-2026-12-31-093712.png". The time is that of the victory. */
fun cardFileName(fight: FinishedFight, zone: ZoneId = ZoneId.systemDefault()): String {
    val time = Instant.ofEpochMilli(fight.finishedAt).atZone(zone)
    return "Rep-Raid-${DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss").format(time)}.png"
}

/**
 * Puts the [card] into the gallery. An app may always add its own pictures there, without any permission,
 * but only since Android 10. This is slow, so call it away from the main thread.
 */
@RequiresApi(Build.VERSION_CODES.Q)
@Throws(IOException::class)
fun ContentResolver.saveToGallery(card: Bitmap, fileName: String) {
    val gallery = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val details = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
        put(MediaStore.MediaColumns.MIME_TYPE, CARD_FILE_TYPE)
        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$CARD_ALBUM")
        put(MediaStore.MediaColumns.IS_PENDING, 1) // Nobody else sees it before it is complete.
    }
    val place = try {
        insert(gallery, details)
    } catch (e: IllegalStateException) { // The gallery found no place for the file.
        throw IOException(e)
    } ?: throw IOException("The gallery didn't take the card")

    var isComplete = false
    try {
        write(card, place)
        update(place, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        isComplete = true
    } finally {
        if (!isComplete) delete(place, null, null) // Otherwise half a picture would take up space forever.
    }
}

/** Writes the [card] into a file that already exists. This is slow too. */
@Throws(IOException::class)
fun ContentResolver.write(card: Bitmap, place: Uri) {
    val file = openOutputStream(place) ?: throw IOException("Can't open $place")
    // PNG keeps every pixel, so it needs no quality. A full phone shows up as false here, not as an exception.
    val isWritten = file.use { card.compress(Bitmap.CompressFormat.PNG, 100, it) }
    if (!isWritten) throw IOException("The card wasn't written completely")
}
