package com.dhafer.repraid.fight

/** Somebody to fight. Bosses are plain data, so a new one needs no new rules. */
data class Boss(
    /** How much damage it takes to win. */
    val health: Int,
) {
    init {
        require(health > 0) { "A boss needs health, but got $health" }
    }
}

/** 18 clean reps in a row beat it, and about 24 when some of them aren't clean. */
val SnoozeSlime = Boss(health = 500)
