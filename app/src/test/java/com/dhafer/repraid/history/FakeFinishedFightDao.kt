package com.dhafer.repraid.history

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Keeps the fights in memory, the newest first. */
class FakeFinishedFightDao : FinishedFightDao {
    private val fights = MutableStateFlow(emptyList<FinishedFight>())

    override fun observeAll() = fights

    override suspend fun insert(fight: FinishedFight) {
        fights.update { listOf(fight.copy(id = it.size + 1L)) + it }
    }
}
