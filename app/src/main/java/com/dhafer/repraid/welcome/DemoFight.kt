package com.dhafer.repraid.welcome

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dhafer.repraid.fight.Fight
import com.dhafer.repraid.fight.SnoozeSlime
import com.dhafer.repraid.fight.Strike
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.reps.Depth
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.reps.FormScore
import kotlinx.coroutines.delay

/** Before the first rep, the hero just stands there, so the player sees who is who. */
private const val WAIT_MS = 900L

/** How long the hero stays at each depth on the way down and up again. */
private const val HALFWAY_MS = 220L
private const val DOWN_MS = 420L

/** Between the end of a hit and the next rep. */
private const val REST_MS = 350L

/** How many reps each hero shows before it is the other one's turn. */
const val DEMO_REPS = 2

/** What each hero shows, so that the player sees both exercises. */
val Hero.demoExercise: Exercise
    get() = when (this) {
        Hero.Male -> Exercise.Squats
        Hero.Female -> Exercise.PushUps
    }

/** The other hero, whose turn is next. */
val Hero.next: Hero get() = Hero.entries[(ordinal + 1) % Hero.entries.size]

/** A fight that plays by itself, with the rules and the pictures of a real one. */
@Stable
class DemoFight {
    private var fight = Fight(SnoozeSlime)

    val strike = Strike(fight)

    /** How far down the hero is. */
    var depth by mutableStateOf(Depth.Up)
        private set

    /** One hero's turn: every rep is a clean one, and hits the boss. */
    suspend fun play() {
        delay(WAIT_MS)
        repeat(DEMO_REPS) {
            goTo(Depth.Halfway, HALFWAY_MS)
            goTo(Depth.Down, DOWN_MS)
            goTo(Depth.Halfway, HALFWAY_MS)
            depth = Depth.Up
            fight = fight.hit(CleanRep)
            strike.play(fight) // Comes back when the damage is gone.
            delay(REST_MS)
        }
    }

    private suspend fun goTo(depth: Depth, stayMs: Long) {
        this.depth = depth
        delay(stayMs)
    }
}

private val CleanRep = FormScore(100, tip = null)
