package com.dhafer.repraid.history

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteFullException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.levels.Levels
import com.dhafer.repraid.reps.Exercise
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The real database, in a file like on the phone. */
@RunWith(AndroidJUnit4::class)
class FightDatabaseTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var database = fightDatabase(context)

    private val squats = FinishedFight(
        finishedAt = 1_000,
        bossId = "snooze-slime",
        exercise = Exercise.Squats,
        reps = 18,
        formScore = 97,
        bestCombo = 18,
    )
    private val pushUps = squats.copy(finishedAt = 2_000, exercise = Exercise.PushUps, reps = 24, formScore = 88, bestCombo = 7)

    @After
    fun close() = database.close()

    private fun savedFights() = runBlocking { database.finishedFights().observeAll().first() }

    /** Saves the way the app does, and waits until it is done. */
    private fun save(fight: FinishedFight, dao: FinishedFightDao = database.finishedFights()) = runBlocking {
        val scope = CoroutineScope(coroutineContext)
        FightHistory(dao, scope).save(fight)
        scope.coroutineContext.job.children.toList().joinAll()
    }

    @Test
    fun `a new player has no fights`() {
        assertEquals(emptyList<FinishedFight>(), savedFights())
    }

    @Test
    fun `fights are still there after closing the app, the newest first`() {
        save(squats)
        save(pushUps)
        database.close()

        database = fightDatabase(context)
        assertEquals(listOf(pushUps.copy(id = 2), squats.copy(id = 1)), savedFights())
        save(squats.copy(finishedAt = 3_000))
        assertEquals(listOf(3L, 2L, 1L), savedFights().map { it.id })
    }

    /**
     * What a player of the first version has on their phone, written without Room. Later versions have to read it too,
     * so don't change this test when a table changes. Add a migration.
     */
    @Test
    fun `an update keeps the fights from version 1`() {
        val file = context.getDatabasePath("fights.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            VERSION_1.forEach(old::execSQL)
            old.version = 1
        }

        assertEquals(listOf(squats.copy(id = 1)), savedFights())
    }

    @Test
    fun `when the file can't be read, screens learn about it and the levels stay away`() = runBlocking {
        val broken = object : FinishedFightDao by FakeFinishedFightDao() {
            override fun observeAll() = flow<List<FinishedFight>> { throw SQLiteDatabaseCorruptException() }
        }
        val history = FightHistory(broken, scope = this)
        assertTrue(history.readFights.single().isFailure)
        assertEquals(emptyList<Levels>(), history.levels.toList())
    }

    @Test
    fun `a full phone doesn't stop the app`() {
        val full = object : FinishedFightDao by FakeFinishedFightDao() {
            override suspend fun insert(fight: FinishedFight) = throw SQLiteFullException()
        }
        save(squats, dao = full) // Would throw here.
    }
}

/** The tables from `schemas/.../1.json`, and one fight. */
private val VERSION_1 = listOf(
    """
    CREATE TABLE finished_fights (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, finishedAt INTEGER NOT NULL, bossId TEXT NOT NULL,
        exercise TEXT NOT NULL, reps INTEGER NOT NULL, formScore INTEGER NOT NULL, bestCombo INTEGER NOT NULL
    )
    """,
    "INSERT INTO finished_fights VALUES (1, 1000, 'snooze-slime', 'Squats', 18, 97, 18)",
    // How Room knows that the tables are the ones it expects.
    "CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)",
    "INSERT INTO room_master_table VALUES (42, 'be9d8a6fb7b9d7644dd5117d4c106989')",
)
