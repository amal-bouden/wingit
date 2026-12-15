package com.example.gestionbudget.data.local

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers

/**
 * The database itself: lists the tables (entities) and hands out the DAOs.
 *
 * VERSION HISTORY
 *  1: transactions, bills
 *  2: transactions get billId / goalId / source, bills get category, new goals table
 *
 * Changing a table on phones that already have data needs a MIGRATION: a few SQL lines that
 * turn the old table into the new one WITHOUT losing rows. Room runs it once, on the first launch
 * of the new version, then checks the result matches the entities exactly.
 */
@Database(
    entities = [TransactionEntity::class, BillEntity::class, GoalEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun billDao(): BillDao
    abstract fun goalDao(): GoalDao

    companion object {
        /** 1 -> 2: new nullable columns (old rows get NULL) and the goals table. */
        val MIGRATION_1_2 = Migration(1, 2) { connection ->
            connection.execSQL("ALTER TABLE transactions ADD COLUMN billId TEXT")
            connection.execSQL("ALTER TABLE transactions ADD COLUMN goalId TEXT")
            connection.execSQL("ALTER TABLE transactions ADD COLUMN source TEXT")
            connection.execSQL("ALTER TABLE bills ADD COLUMN category TEXT")
            connection.execSQL(
                "CREATE TABLE IF NOT EXISTS goals (" +
                    "id TEXT NOT NULL, name TEXT NOT NULL, target REAL NOT NULL, deadline INTEGER, " +
                    "monthlyAuto REAL NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, " +
                    "deleted INTEGER NOT NULL, dirty INTEGER NOT NULL, PRIMARY KEY(id))"
            )
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder<AppDatabase>(context.applicationContext, "gestionbudget.db")
                // Every query runs on the IO thread pool, never on the main (UI) thread.
                .setQueryCoroutineContext(Dispatchers.IO)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
