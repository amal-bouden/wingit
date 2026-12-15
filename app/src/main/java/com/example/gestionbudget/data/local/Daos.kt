package com.example.gestionbudget.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * A DAO (Data Access Object) lists the questions we can ask the database, written in SQL.
 * We only write the interface; Room's code generator (KSP) writes the implementation at build time
 * and checks every query against the tables, so a typo in SQL becomes a build error, not a crash.
 *
 * Two kinds of functions:
 *  - returning Flow: a live query. Whenever the table changes, it emits the new result,
 *    so the screens update by themselves.
 *  - suspend: a one-time read or write that runs off the main thread.
 */
@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions WHERE deleted = 0 ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: String): TransactionEntity?

    /** Insert, or replace if a row with the same id exists. */
    @Upsert
    suspend fun upsert(items: List<TransactionEntity>)

    @Query("UPDATE transactions SET deleted = 1, dirty = 1, updatedAt = :now WHERE id IN (:ids)")
    suspend fun markDeleted(ids: List<String>, now: Long)

    @Query("UPDATE transactions SET deleted = 1, dirty = 1, updatedAt = :now WHERE deleted = 0")
    suspend fun markAllDeleted(now: Long)

    /** Deleting a goal also deletes the transfers that belong to it. */
    @Query("UPDATE transactions SET deleted = 1, dirty = 1, updatedAt = :now WHERE goalId = :goalId AND deleted = 0")
    suspend fun markGoalTransfersDeleted(goalId: String, now: Long)

    // ---- used by the sync ----

    @Query("SELECT * FROM transactions WHERE dirty = 1")
    suspend fun getDirty(): List<TransactionEntity>

    /** Only clears the flag if the row didn't change again while we were uploading. */
    @Query("UPDATE transactions SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markClean(id: String, updatedAt: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteEverything()
}

@Dao
interface BillDao {

    @Query("SELECT * FROM bills WHERE deleted = 0 ORDER BY dueDay")
    fun observeAll(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun getById(id: String): BillEntity?

    @Upsert
    suspend fun upsert(items: List<BillEntity>)

    @Query("UPDATE bills SET deleted = 1, dirty = 1, updatedAt = :now WHERE id = :id")
    suspend fun markDeleted(id: String, now: Long)

    @Query("SELECT * FROM bills WHERE dirty = 1")
    suspend fun getDirty(): List<BillEntity>

    @Query("UPDATE bills SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markClean(id: String, updatedAt: Long)

    @Query("DELETE FROM bills")
    suspend fun deleteEverything()
}

@Dao
interface GoalDao {

    @Query("SELECT * FROM goals WHERE deleted = 0 ORDER BY createdAt")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun getById(id: String): GoalEntity?

    @Upsert
    suspend fun upsert(items: List<GoalEntity>)

    @Query("UPDATE goals SET deleted = 1, dirty = 1, updatedAt = :now WHERE id = :id")
    suspend fun markDeleted(id: String, now: Long)

    @Query("SELECT * FROM goals WHERE dirty = 1")
    suspend fun getDirty(): List<GoalEntity>

    @Query("UPDATE goals SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markClean(id: String, updatedAt: Long)

    @Query("DELETE FROM goals")
    suspend fun deleteEverything()
}
