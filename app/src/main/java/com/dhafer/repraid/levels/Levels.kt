package com.dhafer.repraid.levels

import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.reps.Exercise

/** What the player trains. Each has its own level. */
enum class Muscles { Legs, Arms }

val Exercise.muscles: Muscles
    get() = when (this) {
        Exercise.Squats -> Muscles.Legs
        Exercise.PushUps -> Muscles.Arms
    }

/**
 * What a won fight is worth. Not the reps, because clean reps hit harder:
 * with those, the player who does them badly would need more and get more.
 */
val FinishedFight.xp: Int get() = XP_PER_WIN + formScore

private const val XP_PER_WIN = 100

/** Level 1 needs 100 XP to the next one, level 2 needs 200, level 3 needs 300. */
private const val XP_PER_LEVEL = 100

/** How far the player is with one kind of [Muscles]. [xp] is everything they ever got. */
data class Level(val xp: Int = 0) {
    /** Starts with 1. */
    val number: Int

    /** The XP since this level began. */
    val xpInLevel: Int

    init {
        var number = 1
        var rest = xp
        while (rest >= number * XP_PER_LEVEL) {
            rest -= number * XP_PER_LEVEL
            number++
        }
        this.number = number
        xpInLevel = rest
    }

    /** What this level needs from its beginning to the next one. */
    val xpToNext: Int get() = number * XP_PER_LEVEL
}

/** The player's levels. They aren't saved, but added up from the saved fights, so the two always agree. */
data class Levels(val legs: Level = Level(), val arms: Level = Level()) {

    constructor(fights: List<FinishedFight>) : this(fights.level(Muscles.Legs), fights.level(Muscles.Arms))

    operator fun get(muscles: Muscles): Level = when (muscles) {
        Muscles.Legs -> legs
        Muscles.Arms -> arms
    }
}

private fun List<FinishedFight>.level(muscles: Muscles) =
    Level(xp = filter { it.exercise.muscles == muscles }.sumOf { it.xp })

/** What the player got for a won fight. */
data class LevelGain(val muscles: Muscles, val xp: Int, val before: Level) {
    val after: Level get() = Level(before.xp + xp)
    val isLevelUp: Boolean get() = after.number > before.number
}

/** What [fight] adds to these levels. */
fun Levels.gainFrom(fight: FinishedFight): LevelGain {
    val muscles = fight.exercise.muscles
    return LevelGain(muscles, fight.xp, before = this[muscles])
}
