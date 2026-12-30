package com.dhafer.repraid.fight

/** Writes down what would be heard and felt. */
class FakeFightEffects : FightEffects {
    val hits = mutableListOf<HitStrength>()
    var victories = 0

    override fun hit(strength: HitStrength) {
        hits += strength
    }

    override fun victory() {
        victories++
    }
}
