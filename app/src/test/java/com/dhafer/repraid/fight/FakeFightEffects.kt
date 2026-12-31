package com.dhafer.repraid.fight

/** Writes down what would be heard and felt. */
class FakeFightEffects : FightEffects {
    val hits = mutableListOf<HitStrength>()
    val moves = mutableListOf<BossMove>()
    var crashes = 0
    var victories = 0

    override fun hit(strength: HitStrength) {
        hits += strength
    }

    override fun move(move: BossMove) {
        moves += move
    }

    override fun crash() {
        crashes++
    }

    override fun victory() {
        victories++
    }
}
