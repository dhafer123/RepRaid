package com.dhafer.repraid.card

import android.app.Activity
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.R
import com.dhafer.repraid.fight.SnoozeSlimeSprites
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.theme.RepRaidTheme
import java.io.File
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Taps "Save image" on the real screen, with a gallery that keeps its pictures in a folder. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // Really draws.
class SaveCardTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var gallery: FakeGallery

    private val fight = FinishedFight(
        finishedAt = 1_798_706_232_000,
        bossId = "snooze-slime",
        exercise = Exercise.Squats,
        reps = 24,
        formScore = 88,
        bestCombo = 7,
    )

    @Before
    fun setUp() {
        gallery = Robolectric.buildContentProvider(FakeGallery::class.java).create(MediaStore.AUTHORITY).get()
        gallery.folder = folder.root
    }

    /** Sets the content like the real activity, which does it again after the phone is turned. */
    private fun showCard() = compose.activityRule.scenario.onActivity { it.setContent(content = screen) }

    private val screen = @Composable { RepRaidTheme { VictoryCardScreen(Hero.Female, SnoozeSlimeSprites, fight) } }

    private fun tapSave() = compose.onNodeWithText("Save image").performScrollTo().performClick()

    private fun waitFor(text: String) {
        compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    private val savedText = "It's in your gallery, in the album \"Rep Raid\"."

    private fun card(): Bitmap =
        drawVictoryCard(compose.activity, Hero.Female, SnoozeSlimeSprites, fight).asAndroidBitmap()

    @Test
    fun `one tap puts the whole card into the gallery`() {
        showCard()
        tapSave()
        waitFor(savedText)
        waitFor("Saved! Now go flex.")

        val (details, file) = gallery.pictures.values.single()
        assertTrue(card().sameAs(BitmapFactory.decodeFile(file.path)))
        assertEquals("Pictures/Rep Raid", details.getAsString(MediaStore.MediaColumns.RELATIVE_PATH))
        assertEquals("image/png", details.getAsString(MediaStore.MediaColumns.MIME_TYPE))
        assertEquals(cardFileName(fight), details.getAsString(MediaStore.MediaColumns.DISPLAY_NAME))
        assertEquals(0, details.getAsInteger(MediaStore.MediaColumns.IS_PENDING)) // Other apps can see it.
    }

    @Test
    fun `a saved card can't be saved twice, also after turning the phone`() {
        showCard()
        tapSave()
        waitFor(savedText)
        compose.onNodeWithText("Save image").assertDoesNotExist()

        compose.activityRule.scenario.recreate()
        showCard()
        waitFor(savedText)
        compose.onNodeWithText("Save image").assertDoesNotExist()
        assertEquals(1, gallery.pictures.size)
    }

    @Test
    fun `when it doesn't work, the screen says so, nothing is left behind, and a second try is possible`() {
        val problem = "The image wasn't saved. Is your phone full?"
        showCard()
        gallery.isFull = true
        tapSave()
        waitFor(problem)
        assertEquals(0, gallery.pictures.size)

        gallery.takesNothing = true
        tapSave()
        compose.waitForIdle()
        waitFor(problem)

        gallery.isFull = false
        gallery.takesNothing = false
        tapSave()
        waitFor(savedText)
        compose.onNodeWithText(problem).assertDoesNotExist()
        assertEquals(1, gallery.pictures.size)
    }

    @Test
    @Config(sdk = [28])
    fun `on Android 9 the player chooses the place, because the gallery needs a permission there`() {
        showCard()
        tapSave()
        compose.waitForIdle()
        cancelOrChoose(null)
        compose.onNodeWithText("Save image").assertExists() // Nothing was saved, so nothing is claimed.

        tapSave()
        compose.waitForIdle()
        val place = Uri.parse("content://${MediaStore.AUTHORITY}/chosen")
        gallery.pictures[place] = ContentValues() to File(folder.root, "chosen.png")
        cancelOrChoose(place)
        waitFor("Saved! Now go flex.")
        compose.onNodeWithText(savedText).assertDoesNotExist() // The player knows the place better.
        assertTrue(File(folder.root, "chosen.png").length() > 0)
    }

    private fun cancelOrChoose(place: Uri?) {
        val activity = shadowOf(compose.activity)
        val request = activity.nextStartedActivityForResult.intent
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, request.action)
        assertEquals("image/png", request.type)
        assertEquals(cardFileName(fight), request.getStringExtra(Intent.EXTRA_TITLE))
        compose.runOnUiThread {
            if (place == null) {
                activity.receiveResult(request, Activity.RESULT_CANCELED, null)
            } else {
                activity.receiveResult(request, Activity.RESULT_OK, Intent().setData(place))
            }
        }
    }

    @Test
    fun `every card has one of the cheers`() {
        val cheers = compose.activity.resources.getStringArray(R.array.card_saved)
        var number by mutableIntStateOf(0)
        compose.setContent {
            key(number) { RepRaidTheme { VictoryCardScreen(Hero.Male, SnoozeSlimeSprites, fight.copy(finishedAt = fight.finishedAt + number)) } }
        }
        for (cheer in cheers) {
            tapSave()
            waitFor(cheer)
            number++
        }
        assertEquals(cheers.size, gallery.pictures.size)
    }

    @Test
    fun `the file is named after the time of the victory`() {
        assertEquals("Rep-Raid-2026-12-31-093712.png", cardFileName(fight, ZoneId.of("Africa/Tunis")))
    }

    /** The part of Android's gallery that the app uses. */
    class FakeGallery : ContentProvider() {
        lateinit var folder: File

        /** What is known about each picture, and its file. */
        val pictures = mutableMapOf<Uri, Pair<ContentValues, File>>()
        var isFull = false
        var takesNothing = false

        override fun onCreate() = true

        override fun insert(uri: Uri, values: ContentValues?): Uri? {
            if (takesNothing) return null
            val place = Uri.withAppendedPath(uri, "${pictures.size + 1}")
            pictures[place] = ContentValues(values) to File(folder, "${pictures.size + 1}.png")
            return place
        }

        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?): Int {
            pictures.getValue(uri).first.putAll(values)
            return 1
        }

        override fun delete(uri: Uri, selection: String?, args: Array<String>?): Int =
            if (pictures.remove(uri) == null) 0 else 1

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
            // Every write to a file opened for reading fails, as on a phone without space.
            val file = pictures.getValue(uri).second.apply { createNewFile() }
            val access = if (isFull) ParcelFileDescriptor.MODE_READ_ONLY else ParcelFileDescriptor.MODE_WRITE_ONLY
            return ParcelFileDescriptor.open(file, access)
        }

        override fun query(uri: Uri, columns: Array<String>?, where: String?, args: Array<String>?, order: String?) = null

        override fun getType(uri: Uri) = null
    }
}
