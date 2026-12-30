package com.dhafer.repraid.hero

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.SpriteAnimation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HeroTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `the choice is still there after a restart`() {
        assertNull(HeroStore(context).hero)
        for (hero in Hero.entries) {
            HeroStore(context).hero = hero
            assertEquals(hero, HeroStore(context).hero)
        }
    }

    @Test
    fun `the frames of one hero's moves have one size, so the hero doesn't jump or grow`() {
        for (hero in Hero.entries) {
            assertEquals(1, hero.idle.sizes().size)
            assertEquals(1, Exercise.entries.flatMap { hero.doing(it).sizes() }.toSet().size)
        }
    }

    @Test
    fun `each hero has their own frames for each exercise`() {
        val frames = Hero.entries.flatMap { hero -> Exercise.entries.flatMap { hero.doing(it).frames } }
        assertEquals(12, frames.toSet().size)
    }

    private fun SpriteAnimation.sizes(): Set<Pair<Int, Int>> = frames.map { id ->
        val options = BitmapFactory.Options().apply { inScaled = false }
        val picture = BitmapFactory.decodeResource(context.resources, id, options)
        picture.width to picture.height
    }.toSet()
}
