package com.dhafer.repraid.sound

/** Writes down what would be heard. */
class FakeGameSounds : GameSounds {
    private val played = mutableListOf<GameSound>()

    override fun play(sound: GameSound) {
        played += sound
    }

    /** Everything since the last time somebody asked. */
    fun heard(): List<GameSound> = played.toList().also { played.clear() }
}
