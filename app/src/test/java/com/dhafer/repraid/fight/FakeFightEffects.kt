package com.dhafer.repraid.fight

/** Writes down what would be heard and felt. */
class FakeFightEffects : FightEffects {
    val hits = mutableListOf<HitStrength>()
    val bossSounds = mutableListOf<BossSound>()
    var victories = 0

    override fun hit(strength: HitStrength) {
        hits += strength
    }

    override fun boss(sound: BossSound) {
        bossSounds += sound
    }

    override fun victory() {
        victories++
    }
}
