package com.dhafer.repraid.fight

/** Somebody to fight. Bosses are plain data, so a new one needs no new rules. */
data class Boss(
    /** How much damage it takes to win. */
    val health: Int,
    /** What it does by itself. Without moves, it only takes the hits. */
    val moves: Set<BossMove> = emptySet(),
) {
    init {
        require(health > 0) { "A boss needs health, but got $health" }
    }
}

/** What a boss can do. What that looks like is in its [BossSprites]. */
enum class BossMove {
    /** The answer to a weak rep. The combo is over anyway, and now the player sees who ended it. */
    Punish,

    /** While the player rests, the boss eats and gets some health back. */
    Snack,

    /**
     * When the boss is down to half its health, it makes its skin hard. For the next reps, only critical hits do
     * full damage.
     */
    Quake,
}

/** 18 clean reps in a row beat it, and about 24 when some of them aren't clean. */
val SnoozeSlime = Boss(health = 500)

/** 26 clean reps in a row beat it. */
val CouchGolem = Boss(health = 750, moves = setOf(BossMove.Punish, BossMove.Snack))

/** The last boss. 34 clean reps in a row beat it. */
val KettleKing = Boss(health = 1_000, moves = setOf(BossMove.Punish, BossMove.Quake))
