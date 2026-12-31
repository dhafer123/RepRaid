package com.dhafer.repraid.history

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FinishedFightDao {
    /** All fights, the newest first. Sends the whole list again after each change. */
    @Query("SELECT * FROM finished_fights ORDER BY finishedAt DESC, id DESC")
    fun observeAll(): Flow<List<FinishedFight>>

    @Insert
    suspend fun insert(fight: FinishedFight)
}
