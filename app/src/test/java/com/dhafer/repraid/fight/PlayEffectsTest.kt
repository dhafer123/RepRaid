package com.dhafer.repraid.fight

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.reps.FormScore
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** When the hits are heard and felt. */
@RunWith(AndroidJUnit4::class)
class PlayEffectsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val clean = FormScore(100, tip = null)
    private val normal = FormScore(70, tip = null)
    private val weak = FormScore(30, tip = null)

    private var fight by mutableStateOf(Fight(Boss(health = 40)))
    private val effects = FakeFightEffects()

    private var sprites = SnoozeSlimeSprites

    private val content = @Composable { PlayEffects(rememberStrike(fight, sprites.defeat), sprites, effects) }

    private fun show() {
        compose.mainClock.autoAdvance = false
        compose.activityRule.scenario.onActivity { it.setContent(content = content) }
        compose.mainClock.advanceTimeByFrame()
    }

    private fun hit(score: FormScore, thenPlayMs: Long) {
        compose.runOnUiThread { fight = fight.hit(score) }
        play(thenPlayMs)
    }

    /** In small steps, like the frames of a phone. While the clock stands still, Compose notices changes only when asked. */
    private fun play(ms: Long) = repeat((ms / 10).toInt()) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(10, ignoreFrameDuration = true)
    }

    @Test
    fun `a hit is heard when the punch arrives, not when the rep counts`() {
        show()
        hit(normal, thenPlayMs = PUNCH_MS - 50L)
        assertEquals(emptyList<HitStrength>(), effects.hits)
        play(120)
        assertEquals(listOf(HitStrength.Normal), effects.hits)
        play(5_000)
        assertEquals(listOf(HitStrength.Normal), effects.hits)
    }

    @Test
    fun `every hit is heard, also an equal one while the last is still playing`() {
        show()
        hit(weak, thenPlayMs = 800)
        hit(weak, thenPlayMs = 800)
        hit(clean, thenPlayMs = 800)
        assertEquals(listOf(HitStrength.Weak, HitStrength.Weak, HitStrength.Critical), effects.hits)
        assertEquals(0, effects.victories)
    }

    @Test
    fun `the victory is heard once, after the last hit`() {
        show()
        hit(clean, thenPlayMs = 2_000)
        hit(clean, thenPlayMs = 800)
        assertEquals(2, effects.hits.size)
        assertEquals(0, effects.victories)
        play(400)
        assertEquals(1, effects.victories)

        compose.activityRule.scenario.recreate() // Turning the phone.
        show()
        play(2_000)
        assertEquals(1, effects.victories)
        assertEquals(2, effects.hits.size)
    }

    @Test
    fun `the slam is heard after the weak hit, and the snack without one`() {
        sprites = CouchGolemSprites
        fight = Fight(CouchGolem)
        show()
        hit(weak, thenPlayMs = HIT_END_MS + MOVE_LANDS_MS - 50L)
        assertEquals(listOf(HitStrength.Weak), effects.hits)
        assertEquals(emptyList<BossSound>(), effects.bossSounds)
        play(120)
        assertEquals(listOf(BossSound.Slam), effects.bossSounds)
        play(5_000)

        hit(clean, thenPlayMs = 5_000)
        compose.runOnUiThread { fight = fight.rest() }
        play(5_000)
        assertEquals(listOf(BossSound.Slam, BossSound.Popcorn), effects.bossSounds)
        assertEquals(listOf(HitStrength.Weak, HitStrength.Critical), effects.hits)
    }

    @Test
    fun `a boss that falls apart crashes once, and the victory waits for the end`() {
        sprites = CouchGolemSprites
        val defeat = CouchGolemSprites.defeat!!
        fight = Fight(CouchGolem, bossHealth = 10)
        show()
        hit(clean, thenPlayMs = HIT_END_MS + defeat.crashMs - 50L)
        assertEquals(emptyList<BossSound>(), effects.bossSounds)
        play(120)
        assertEquals(listOf(BossSound.ArmchairBursts), effects.bossSounds)
        assertEquals(0, effects.victories)
        play(defeat.lengthMs.toLong())
        assertEquals(listOf(BossSound.ArmchairBursts), effects.bossSounds)
        assertEquals(1, effects.victories)

        compose.activityRule.scenario.recreate() // Turning the phone.
        show()
        play(3_000)
        assertEquals(listOf(BossSound.ArmchairBursts), effects.bossSounds)
        assertEquals(1, effects.victories)
    }

    @Test
    fun `Kettle King has his own sounds`() {
        sprites = KettleKingSprites
        fight = Fight(KettleKing)
        show()
        hit(weak, thenPlayMs = 5_000)
        compose.runOnUiThread { fight = Fight(KettleKing, bossHealth = 510) }
        play(5_000)
        hit(clean, thenPlayMs = 5_000)
        compose.runOnUiThread { fight = Fight(KettleKing, bossHealth = 10) }
        play(5_000)
        hit(clean, thenPlayMs = 5_000)
        assertEquals(listOf(BossSound.ChainCracks, BossSound.Quake, BossSound.IronSplits), effects.bossSounds)
        assertEquals(1, effects.victories)
    }

    @Test
    fun `the next fight has its own victory`() {
        show()
        repeat(2) { hit(clean, thenPlayMs = 2_000) }
        compose.runOnUiThread { fight = Fight(fight.boss) }
        play(500)
        assertEquals(1, effects.victories)
        repeat(2) { hit(clean, thenPlayMs = 2_000) }
        assertEquals(2, effects.victories)
    }
}
