package com.dhafer.repraid.card

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.R
import com.dhafer.repraid.fight.BossSprites
import com.dhafer.repraid.fight.CouchGolemSprites
import com.dhafer.repraid.fight.SnoozeSlimeSprites
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.reps.Exercise
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

/** Looks at the pixels of the picture. The words on it are checked as text, where they come from. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // Really draws.
class VictoryCardTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val fight = FinishedFight(
        finishedAt = 1_798_545_600_000,
        bossId = "snooze-slime",
        exercise = Exercise.Squats,
        reps = 24,
        formScore = 88,
        bestCombo = 7,
    )

    private fun draw(
        hero: Hero = Hero.Male,
        fight: FinishedFight = this.fight,
        boss: BossSprites = SnoozeSlimeSprites,
    ): Bitmap = drawVictoryCard(context, hero, boss, fight).asAndroidBitmap()

    private fun sprite(id: Int): Bitmap =
        BitmapFactory.decodeResource(context.resources, id, BitmapFactory.Options().apply { inScaled = false })

    /** Whether all solid pixels of the [sprite] are on this card at [left] and [top], each as one even square. */
    private fun Bitmap.shows(sprite: Bitmap, left: Int, top: Int, scale: Int): Boolean {
        for (y in 0 until sprite.height) for (x in 0 until sprite.width) {
            val color = sprite.getPixel(x, y)
            if (Color.alpha(color) < 255) continue
            for (dy in 0 until scale) for (dx in 0 until scale) {
                if (getPixel(left + x * scale + dx, top + y * scale + dy) != color) return false
            }
        }
        return true
    }

    private fun Bitmap.shows(hero: Hero): Boolean {
        val sprite = sprite(hero.victory.frames.first())
        val left = (CARD_WIDTH - sprite.width * CARD_HERO_SCALE) / 2
        return shows(sprite, left, top = CARD_HERO_BOTTOM - sprite.height * CARD_HERO_SCALE, CARD_HERO_SCALE)
    }

    @Test
    fun `the card has the chosen hero, sharp and in their color`() {
        for (hero in Hero.entries) {
            val card = draw(hero)
            assertEquals(CARD_WIDTH to CARD_HEIGHT, card.width to card.height)
            for (other in Hero.entries) assertEquals("$other on the card of $hero", other == hero, card.shows(other))
            assertEquals(hero.colors.base.toArgb(), card.getPixel(40, 40))
        }
    }

    @Test
    fun `the card has the beaten boss, sharp and in one piece`() {
        val slime = sprite(SnoozeSlimeSprites.defeated)
        val left = CARD_WIDTH - slime.width * CARD_BOSS_SCALE - 30
        for (hero in Hero.entries) {
            assertTrue(draw(hero).shows(slime, left, top = CARD_BOSS_BOTTOM - slime.height * CARD_BOSS_SCALE, CARD_BOSS_SCALE))
        }
    }

    @Test
    fun `a high beaten boss isn't cut off at the top`() {
        val golem = sprite(CouchGolemSprites.defeated)
        val left = CARD_WIDTH - golem.width * CARD_BOSS_SCALE - 30
        val upperHalf = Bitmap.createBitmap(golem, 0, 0, golem.width, golem.height / 2) // Above the hero's flames.
        assertTrue(draw(boss = CouchGolemSprites).shows(upperHalf, left, CARD_BOSS_TOP, CARD_BOSS_SCALE))
    }

    @Test
    fun `the words have the boss, the exercise and the numbers`() {
        val resources = context.resources
        assertEquals("I beat Snooze Slime\nwith 24 squats", resources.cardHeadline(SnoozeSlimeSprites, fight))
        assertEquals("Form score 88, best combo x7", resources.cardScore(fight))
        assertEquals(
            "I beat Snooze Slime\nwith 1 push-up",
            resources.cardHeadline(SnoozeSlimeSprites, fight.copy(exercise = Exercise.PushUps, reps = 1)),
        )
    }

    @Test
    fun `every number, the date and the boss's name are drawn on the card`() {
        val card = draw()
        assertTrue(card.sameAs(draw()))
        assertFalse(card.sameAs(draw(boss = CouchGolemSprites)))
        for (other in listOf(
            fight.copy(reps = 25),
            fight.copy(formScore = 89),
            fight.copy(bestCombo = 8),
            fight.copy(exercise = Exercise.PushUps),
            fight.copy(finishedAt = fight.finishedAt + 86_400_000),
        )) assertFalse("$other", card.sameAs(draw(fight = other)))
    }

    @Test
    fun `the phone's screen and text size don't change the card`() {
        val card = draw()
        RuntimeEnvironment.setQualifiers("w360dp-h592dp-hdpi")
        RuntimeEnvironment.setFontScale(2f)
        assertTrue(card.sameAs(draw()))
    }

    @Test
    fun `a card saved as a PNG keeps every pixel`() {
        for (hero in Hero.entries) {
            val card = draw(hero)
            val png = ByteArrayOutputStream().also { card.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
            assertTrue(card.sameAs(BitmapFactory.decodeByteArray(png, 0, png.size)))
        }
    }
}
