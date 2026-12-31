package com.dhafer.repraid.history

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver

/**
 * The file with everything the player has done. It survives an update of the app.
 *
 * When a table changes, raise the version and add a migration, which says how to change the old table.
 * Without one, the app can't open the players' files. Never let Room start over with an empty file instead.
 */
@Database(entities = [FinishedFight::class], version = 1)
abstract class FightDatabase : RoomDatabase() {
    abstract fun finishedFights(): FinishedFightDao
}

/** Opens the file, or makes it on the first use. This uses the phone's own SQLite, so the app doesn't have to bring one. */
fun fightDatabase(context: Context): FightDatabase =
    Room.databaseBuilder<FightDatabase>(context, "fights.db")
        .setDriver(AndroidSQLiteDriver())
        .build()
