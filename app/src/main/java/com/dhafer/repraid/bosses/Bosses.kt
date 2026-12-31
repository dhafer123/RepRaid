package com.dhafer.repraid.bosses

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dhafer.repraid.fight.Boss
import com.dhafer.repraid.fight.BossSprites
import com.dhafer.repraid.fight.CouchGolem
import com.dhafer.repraid.fight.CouchGolemSprites
import com.dhafer.repraid.fight.KettleKing
import com.dhafer.repraid.fight.KettleKingSprites
import com.dhafer.repraid.fight.SnoozeSlime
import com.dhafer.repraid.fight.SnoozeSlimeSprites

/** One line of the boss list. */
sealed interface ListedBoss {
    @get:StringRes
    val name: Int
}

/** A boss the player can fight. */
class Opponent(
    /** Saved with each fight, so don't change it. Each boss needs its own. */
    val id: String,
    val boss: Boss,
    val sprites: BossSprites,
) : ListedBoss {
    override val name get() = sprites.name
}

/** A boss that comes later. It has no id and no health, so there is no way to open a fight against it. */
class LockedBoss(
    @param:StringRes override val name: Int,
    /** Its dark shape. */
    @param:DrawableRes val shape: Int,
) : ListedBoss

val SnoozeSlimeOpponent = Opponent("snooze-slime", SnoozeSlime, SnoozeSlimeSprites)

val CouchGolemOpponent = Opponent("couch-golem", CouchGolem, CouchGolemSprites)

val KettleKingOpponent = Opponent("kettle-king", KettleKing, KettleKingSprites)

/** All bosses, from the first to the last. For a new one, add an [Opponent] here. No screen has to change. */
val AllBosses: List<ListedBoss> = listOf(
    SnoozeSlimeOpponent,
    CouchGolemOpponent,
    KettleKingOpponent,
)

/** The opponent with this [id], or the first one if there is none. */
fun List<ListedBoss>.opponent(id: String? = null): Opponent {
    val opponents = filterIsInstance<Opponent>()
    return opponents.find { it.id == id } ?: opponents.first()
}
