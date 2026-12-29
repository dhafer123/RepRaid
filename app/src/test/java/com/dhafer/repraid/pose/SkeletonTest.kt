package com.dhafer.repraid.pose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.ui.theme.MaleHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Where the skeleton lands on the screen. The native graphics mode really draws the pixels. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi") // One dp is one pixel.
class SkeletonTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun place(pictureX: Float, pictureY: Float, screen: Size) =
        placeOnScreen(bodyAt(0, pictureX, pictureY).points.first(), pictureRatio = 0.75f, screen)

    @Test
    fun `x is flipped, because the screen is a mirror`() {
        val screen = Size(300f, 400f) // The same shape as the picture, so nothing is cut off.

        assertEquals(Offset(300f, 0f), place(0f, 0f, screen))
        assertEquals(Offset(150f, 200f), place(0.5f, 0.5f, screen))
        assertEquals(Offset(75f, 400f), place(0.75f, 1f, screen))
    }

    @Test
    fun `a tall screen cuts off the sides of the picture`() {
        val screen = Size(400f, 800f) // The picture becomes 600 x 800, so 100 is cut off on each side.

        assertEquals(Offset(500f, 0f), place(0f, 0f, screen))
        assertEquals(Offset(-100f, 800f), place(1f, 1f, screen))
        assertEquals(Offset(350f, 200f), place(0.25f, 0.25f, screen))
    }

    @Test
    fun `a wide screen cuts off the top and bottom of the picture`() {
        val screen = Size(600f, 400f) // The picture becomes 600 x 800, so 200 is cut off above and below.

        assertEquals(Offset(600f, -200f), place(0f, 0f, screen))
        assertEquals(Offset(450f, 200f), place(0.25f, 0.5f, screen))
    }

    @Test
    fun `joints and bones are drawn over the mirrored picture`() {
        val leftSide = bodyAt(pictureX = 0.7f, pictureY = 0.3f).points
        val rightSide = bodyAt(pictureX = 0.3f, pictureY = 0.3f).points
        // The left shoulder is point 11 and the right one is 12. The rest can't be seen.
        val body = bodyAt(visibility = 0f).let { hidden ->
            hidden.copy(points = hidden.points.toMutableList().also {
                it[11] = leftSide[11]
                it[12] = rightSide[12]
            })
        }
        val image = draw(body)

        // The picture is 300 wide on this 200 x 400 canvas.
        assertEquals(MaleHeroColors.light.toArgb(), image.getPixel(40, 120)) // Left shoulder, on the left.
        assertEquals(MaleHeroColors.light.toArgb(), image.getPixel(160, 120)) // Right shoulder.
        assertEquals(Paper.toArgb(), image.getPixel(100, 120)) // The bone between them.
        assertEquals(Color.Green.toArgb(), image.getPixel(100, 200)) // The hidden joints.
    }

    @Test
    fun `a joint the model is guessing isn't drawn`() {
        val image = draw(bodyAt(visibility = 0.4f))

        assertEquals(Color.Green.toArgb(), image.getPixel(100, 200))
    }

    /** Draws the skeleton on a green canvas of 200 x 400. */
    private fun draw(body: Body): Bitmap {
        compose.setContent {
            RepRaidTheme {
                Skeleton(
                    body,
                    Modifier
                        .requiredSize(200.dp, 400.dp)
                        .background(Color.Green),
                )
            }
        }
        compose.waitForIdle()
        val image = Bitmap.createBitmap(200, 400, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread {
            compose.activity.findViewById<View>(android.R.id.content).draw(Canvas(image))
        }
        return image
    }
}
