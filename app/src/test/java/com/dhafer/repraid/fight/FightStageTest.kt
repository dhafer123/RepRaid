package com.dhafer.repraid.fight

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.R
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.reps.Depth
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.reps.FormScore
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws the stage with one screen pixel per art pixel, and looks which pictures are on it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi") // One dp is one pixel.
class FightStageTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val clean = FormScore(100, tip = null)
    private val weak = FormScore(30, tip = null)

    private var fight by mutableStateOf(Fight(Boss(health = 100)))

    private var depth by mutableStateOf(Depth.Up)

    private fun show(exercise: Exercise = Exercise.Squats) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            FightStage(
                strike = rememberStrike(fight),
                hero = Hero.Male,
                exercise = exercise,
                depth = depth,
                bossSprites = SnoozeSlimeSprites,
                modifier = Modifier
                    .requiredWidth(268.dp)
                    .background(Color.Blue),
            )
        }
        compose.mainClock.advanceTimeByFrame()
    }

    /** Hits the boss, and lets the animation run for so long. */
    private fun hit(score: FormScore, thenPlayMs: Long) {
        compose.runOnUiThread { fight = fight.hit(score) }
        play(thenPlayMs)
    }

    private fun play(ms: Long) = compose.mainClock.advanceTimeBy(ms)

    @Test
    fun `both stand on the floor and breathe`() {
        show()
        assertEquals(setOf(R.drawable.boss_snooze_slime_idle_1), bossPictures())
        assertEquals(setOf(R.drawable.hero_male_idle_1), heroPictures())

        play(700)
        assertEquals(setOf(R.drawable.boss_snooze_slime_idle_2), bossPictures())
        assertEquals(setOf(R.drawable.hero_male_idle_2), heroPictures())
    }

    @Test
    fun `a push-up hero waits with straight arms`() {
        show(Exercise.PushUps)
        play(700)
        assertEquals(setOf(R.drawable.hero_male_push_up_1), heroPictures())
    }

    @Test
    fun `the hero goes down and up with the player`() {
        show()
        depth = Depth.Halfway
        play(50)
        assertEquals(setOf(R.drawable.hero_male_squat_2), heroPictures())
        depth = Depth.Down
        play(50)
        assertEquals(setOf(R.drawable.hero_male_squat_3), heroPictures())
        depth = Depth.Up
        play(50)
        assertEquals(1, heroPictures().count { it in Hero.Male.idle.frames })
    }

    @Test
    fun `the hero copies push-ups too`() {
        show(Exercise.PushUps)
        depth = Depth.Down
        play(50)
        assertEquals(setOf(R.drawable.hero_male_push_up_3), heroPictures())
    }

    @Test
    fun `a clean rep throws the boss back, and then both rest again`() {
        show()
        hit(clean, thenPlayMs = 150)
        assertEquals(emptySet<Int>(), heroPictures()) // On the way.
        assertEquals(1, bossPictures().count { it in SnoozeSlimeSprites.idle.frames })

        play(600)
        assertEquals(setOf(R.drawable.boss_snooze_slime_hit_critical), bossPictures())

        play(400)
        assertEquals(1, heroPictures().count { it in Hero.Male.idle.frames })
        assertEquals(1, bossPictures().count { it in SnoozeSlimeSprites.idle.frames })
    }

    @Test
    fun `a weak rep hurts the boss only a little`() {
        show()
        hit(weak, thenPlayMs = 750)
        assertEquals(setOf(R.drawable.boss_snooze_slime_hit_light), bossPictures())
    }

    @Test
    fun `the boss gets tired and is beaten when the punch lands, not before`() {
        fight = Fight(Boss(health = 60)).hit(clean).hit(weak) // 60 - 22 - 5
        show()
        assertEquals(setOf(R.drawable.boss_snooze_slime_idle_1), bossPictures())

        hit(clean, thenPlayMs = 1_100) // 11 left.
        assertEquals(1, bossPictures().count { it in SnoozeSlimeSprites.tired.frames })

        hit(clean, thenPlayMs = 200)
        assertEquals(1, bossPictures().count { it in SnoozeSlimeSprites.tired.frames })
        play(900)
        assertEquals(setOf(R.drawable.boss_snooze_slime_defeated), bossPictures())
    }

    @Test
    fun `a hit that is over isn't played when the stage opens, and a new fight starts at rest`() {
        fight = fight.hit(clean)
        show()
        assertEquals(setOf(R.drawable.hero_male_idle_1), heroPictures())

        hit(clean, thenPlayMs = 200)
        compose.runOnUiThread { fight = Fight(Boss(health = 100)) }
        play(50)
        assertEquals(1, heroPictures().count { it in Hero.Male.idle.frames })
        assertEquals(1, bossPictures().count { it in SnoozeSlimeSprites.idle.frames })
    }

    @Test
    fun `a rep during the last hit starts a new one right away`() {
        show()
        hit(clean, thenPlayMs = 500)
        hit(clean, thenPlayMs = 100)
        assertEquals(1, bossPictures().count { it in SnoozeSlimeSprites.idle.frames })
        play(650)
        assertEquals(setOf(R.drawable.boss_snooze_slime_hit_critical), bossPictures())
    }

    /** The boss pictures that are on the stage, in the boss's place. */
    private fun bossPictures(): Set<Int> = with(SnoozeSlimeSprites) {
        val all = idle.frames + tired.frames + listOf(hit, criticalHit, defeated)
        val stage = draw()
        all.filter { stage.shows(it, left = 268 - 70 - idle.feet) }.toSet()
    }

    /** The resting hero pictures that are on the stage, in the hero's place. */
    private fun heroPictures(): Set<Int> {
        val stage = draw()
        val idle = Hero.Male.idle
        val copying = Exercise.entries.map { Hero.Male.doing(it) }
        return (listOf(idle) + copying).flatMap { animation ->
            animation.frames.filter { stage.shows(it, left = 48 - animation.feet) }
        }.toSet()
    }

    /** Whether this picture stands here. A few pixels may be hidden, because the fighters touch. */
    private fun Bitmap.shows(id: Int, left: Int): Boolean {
        val options = BitmapFactory.Options().apply { inScaled = false }
        val picture = BitmapFactory.decodeResource(compose.activity.resources, id, options)
        var solid = 0
        var same = 0
        for (x in 0 until picture.width) for (y in 0 until picture.height) {
            val color = picture.getPixel(x, y)
            if (color ushr 24 == 0) continue
            solid++
            if (getPixel(left + x, height - picture.height + y) == color) same++
        }
        return same > solid * 0.9
    }

    private fun draw(): Bitmap {
        val stage = Bitmap.createBitmap(268, 144, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread {
            compose.activity.findViewById<View>(android.R.id.content).draw(Canvas(stage))
        }
        return stage
    }
}
