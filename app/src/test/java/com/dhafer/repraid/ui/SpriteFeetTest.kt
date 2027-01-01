package com.dhafer.repraid.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.bosses.AllBosses
import com.dhafer.repraid.bosses.Opponent
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.reps.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The feet stay where they are while the pictures change. */
@RunWith(AndroidJUnit4::class)
class SpriteFeetTest {

    private val resources = ApplicationProvider.getApplicationContext<Context>().resources

    private fun picture(id: Int): Bitmap =
        BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inScaled = false })

    /** The columns the black outline covers just above the floor. The light around the hero isn't black. */
    private fun Bitmap.onTheFloor(): IntRange {
        val columns = (0 until width).filter { x ->
            (height - 8 until height).any { y ->
                val color = getPixel(x, y)
                val brightness = (color shr 16 and 0xFF) + (color shr 8 and 0xFF) + (color and 0xFF)
                color ushr 24 != 0 && brightness < 200
            }
        }
        return columns.first()..columns.last()
    }

    @Test
    fun `the back shoe stays in place while standing, attacking and celebrating`() {
        for (hero in Hero.entries) {
            for (animation in listOf(hero.idle, hero.attacking(Exercise.Squats), hero.victory)) {
                val shoes = animation.frames.map { picture(it).onTheFloor().first }
                assertTrue("$hero: $shoes", shoes.max() - shoes.min() <= 1)
            }
        }
    }

    @Test
    fun `the feet are in the middle of what touches the floor`() {
        for (hero in Hero.entries) {
            val animations = Exercise.entries.flatMap { listOf(hero.doing(it), hero.attacking(it)) } + hero.idle + hero.victory
            for (animation in animations) {
                val floor = picture(animation.frames.first()).onTheFloor()
                assertEquals("$hero", (floor.first + floor.last + 1) / 2f, animation.feet.toFloat(), 1.5f)
            }
        }
    }

    @Test
    fun `all pictures of an attack or a victory have one size`() {
        for (hero in Hero.entries) for (animation in Exercise.entries.map(hero::attacking) + hero.victory) {
            val sizes = animation.frames.map { picture(it).run { width to height } }
            assertEquals(1, sizes.toSet().size)
        }
    }

    @Test
    fun `pictures of a boss that belong together have one size, and all stand on the floor`() {
        for (sprites in AllBosses.filterIsInstance<Opponent>().map { it.sprites }) {
            val groups = listOfNotNull(
                sprites.idle.frames,
                sprites.tired.frames,
                listOf(sprites.hit, sprites.criticalHit),
                listOf(sprites.defeated),
                sprites.defeat?.animation?.frames,
            ) + sprites.moves.values.flatMap {
                // A boss that jumps has two different sizes.
                if (it.windUpFeet == it.feet) listOf(listOf(it.windUp, it.blow)) else listOf(listOf(it.windUp), listOf(it.blow))
            }
            for (group in groups) {
                val pictures = group.map { picture(it) }
                assertEquals(1, pictures.map { it.width to it.height }.toSet().size)
                for (picture in pictures) {
                    assertTrue("too high for the stage", picture.height <= 156)
                    val lowest = (0 until picture.height).last { y ->
                        (0 until picture.width).any { x -> picture.getPixel(x, y) ushr 24 != 0 }
                    }
                    assertTrue(picture.height - lowest <= 4)
                }
            }
        }
    }
}
