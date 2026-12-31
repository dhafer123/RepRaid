package com.dhafer.repraid.history

import android.database.SQLException
import android.util.Log
import com.dhafer.repraid.di.AppScope
import com.dhafer.repraid.levels.Levels
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** All fights the player has won on this phone. */
@Singleton
class FightHistory @Inject constructor(
    private val dao: FinishedFightDao,
    @param:AppScope private val scope: CoroutineScope,
) {
    /** The newest first. */
    val fights: Flow<List<FinishedFight>> = dao.observeAll()

    /** The levels from all those fights. When the file can't be read, nothing comes, because level 1 would be wrong. */
    val levels: Flow<Levels> = fights
        .map { Levels(it) }
        .catch { e -> if (e is SQLException) Log.e(TAG, "The fights can't be read", e) else throw e }

    /** Returns right away. The fight is saved even when the player leaves the screen in the same moment. */
    fun save(fight: FinishedFight) {
        scope.launch {
            try {
                dao.insert(fight)
            } catch (e: SQLException) { // For example, the phone is full. The victory is still worth showing.
                Log.e(TAG, "The fight wasn't saved", e)
            }
        }
    }

    private companion object {
        const val TAG = "FightHistory"
    }
}
