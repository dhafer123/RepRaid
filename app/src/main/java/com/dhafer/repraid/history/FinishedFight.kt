package com.dhafer.repraid.history

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.dhafer.repraid.reps.Exercise
import kotlinx.serialization.Serializable

/** A won fight, with the numbers from the victory screen. Serializable, because the victory card is opened with it. */
@Serializable
@Entity(tableName = "finished_fights")
data class FinishedFight(
    /** The database gives each fight its number, starting with 1. */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** When the boss was beaten, in milliseconds since 1970. */
    val finishedAt: Long,
    /** The id of the [com.dhafer.repraid.bosses.Opponent]. */
    val bossId: String,
    /** Room saves its name. */
    val exercise: Exercise,
    val reps: Int,
    /** The average of all reps, from 0 to 100. */
    val formScore: Int,
    val bestCombo: Int,
)
