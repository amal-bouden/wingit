package com.example.gestionbudget.data.sync

import com.example.gestionbudget.data.local.GoalDao
import com.example.gestionbudget.data.remote.RemoteGoal
import com.example.gestionbudget.data.local.BillDao
import com.example.gestionbudget.data.local.TransactionDao
import com.example.gestionbudget.data.remote.AuthRepository
import com.example.gestionbudget.data.remote.RemoteBill
import com.example.gestionbudget.data.remote.RemoteTransaction
import com.example.gestionbudget.data.remote.toEntity
import com.example.gestionbudget.data.remote.toRemote
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Where the sync remembers how far it has downloaded. Implemented with DataStore. */
interface SyncCursorStore {
    suspend fun syncCursor(table: String): Long
    suspend fun setSyncCursor(table: String, value: Long)
}

sealed interface SyncStatus {
    data object NotConfigured : SyncStatus                 // no Supabase keys in the app
    data object SignedOut : SyncStatus                     // keys OK, nobody signed in
    data object Syncing : SyncStatus
    data class Synced(val at: Long) : SyncStatus
    data class Failed(val message: String) : SyncStatus    // usually: no internet
}

/**
 * Two-way sync between the phone (Room) and the server (Supabase Postgres).
 *
 *  1. PUSH: upload every row marked dirty, then mark it clean.
 *  2. PULL: download every row the server changed since last time, and keep it
 *           unless the phone has a newer, not-yet-uploaded version ("last write wins").
 *
 * The server only ever returns the signed-in user's rows: that's enforced by the database
 * itself (Row Level Security), not by trusting the app.
 */
class SyncManager(
    private val client: SupabaseClient?,
    private val auth: AuthRepository,
    private val transactionDao: TransactionDao,
    private val billDao: BillDao,
    private val goalDao: GoalDao,
    private val cursors: SyncCursorStore,
    private val scope: CoroutineScope,
    // Extra step run inside every sync (the profile + photo), so it shares the same status and lock.
    private val extraSync: suspend (SupabaseClient, String) -> Unit = { _, _ -> },
) {
    private val _status = MutableStateFlow<SyncStatus>(if (client == null) SyncStatus.NotConfigured else SyncStatus.SignedOut)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    private val mutex = Mutex()   // only one sync at a time
    private var pending: Job? = null

    /**
     * Called after every local change. Waits a moment so 5 quick edits become 1 upload
     * (this trick is called "debouncing").
     */
    fun requestSync() {
        if (client == null || auth.currentUserId() == null) return
        pending?.cancel()
        pending = scope.launch {
            delay(1500)
            syncNow()
        }
    }

    suspend fun syncNow() {
        val client = client ?: run { _status.value = SyncStatus.NotConfigured; return }
        val userId = auth.currentUserId() ?: run { _status.value = SyncStatus.SignedOut; return }
        mutex.withLock {
            _status.value = SyncStatus.Syncing
            _status.value = try {
                syncTransactions(client, userId)
                syncBills(client, userId)
                syncGoals(client, userId)
                extraSync(client, userId)
                SyncStatus.Synced(System.currentTimeMillis())
            } catch (e: Exception) {
                SyncStatus.Failed(e.message?.lineSequence()?.firstOrNull()?.take(120) ?: "Sync failed")
            }
        }
    }

    private suspend fun syncTransactions(client: SupabaseClient, userId: String) {
        // 1. Push
        val dirty = transactionDao.getDirty()
        if (dirty.isNotEmpty()) {
            client.from(TRANSACTIONS).upsert(dirty.map { it.toRemote(userId) })
            dirty.forEach { transactionDao.markClean(it.id, it.updatedAt) }
        }
        // 2. Pull
        val cursor = cursors.syncCursor(TRANSACTIONS)
        val changed = client.from(TRANSACTIONS).select {
            filter { gt("synced_at", cursor) }
        }.decodeList<RemoteTransaction>()
        val toKeep = changed.filter { remote ->
            val local = transactionDao.getById(remote.id)
            local == null || remote.updatedAt > local.updatedAt || (!local.dirty && remote.updatedAt == local.updatedAt)
        }
        if (toKeep.isNotEmpty()) transactionDao.upsert(toKeep.map { it.toEntity() })
        changed.mapNotNull { it.syncedAt }.maxOrNull()?.let { cursors.setSyncCursor(TRANSACTIONS, it) }
    }

    private suspend fun syncBills(client: SupabaseClient, userId: String) {
        val dirty = billDao.getDirty()
        if (dirty.isNotEmpty()) {
            client.from(BILLS).upsert(dirty.map { it.toRemote(userId) })
            dirty.forEach { billDao.markClean(it.id, it.updatedAt) }
        }
        val cursor = cursors.syncCursor(BILLS)
        val changed = client.from(BILLS).select {
            filter { gt("synced_at", cursor) }
        }.decodeList<RemoteBill>()
        val toKeep = changed.filter { remote ->
            val local = billDao.getById(remote.id)
            local == null || remote.updatedAt > local.updatedAt || (!local.dirty && remote.updatedAt == local.updatedAt)
        }
        if (toKeep.isNotEmpty()) billDao.upsert(toKeep.map { it.toEntity() })
        changed.mapNotNull { it.syncedAt }.maxOrNull()?.let { cursors.setSyncCursor(BILLS, it) }
    }

    private suspend fun syncGoals(client: SupabaseClient, userId: String) {
        val dirty = goalDao.getDirty()
        if (dirty.isNotEmpty()) {
            client.from(GOALS).upsert(dirty.map { it.toRemote(userId) })
            dirty.forEach { goalDao.markClean(it.id, it.updatedAt) }
        }
        val cursor = cursors.syncCursor(GOALS)
        val changed = client.from(GOALS).select {
            filter { gt("synced_at", cursor) }
        }.decodeList<RemoteGoal>()
        val toKeep = changed.filter { remote ->
            val local = goalDao.getById(remote.id)
            local == null || remote.updatedAt > local.updatedAt || (!local.dirty && remote.updatedAt == local.updatedAt)
        }
        if (toKeep.isNotEmpty()) goalDao.upsert(toKeep.map { it.toEntity() })
        changed.mapNotNull { it.syncedAt }.maxOrNull()?.let { cursors.setSyncCursor(GOALS, it) }
    }

    /** After sign-out: forget this account's data on the phone. It stays safe on the server. */
    suspend fun clearLocalAccountData() {
        pending?.cancel()
        mutex.withLock {
            transactionDao.deleteEverything()
            billDao.deleteEverything()
            goalDao.deleteEverything()
            cursors.setSyncCursor(TRANSACTIONS, 0L)
            cursors.setSyncCursor(BILLS, 0L)
            cursors.setSyncCursor(GOALS, 0L)
            _status.value = if (client == null) SyncStatus.NotConfigured else SyncStatus.SignedOut
        }
    }

    fun markSignedOut() {
        if (client != null) _status.value = SyncStatus.SignedOut
    }

    private companion object {
        const val TRANSACTIONS = "transactions"
        const val BILLS = "bills"
        const val GOALS = "goals"
    }
}
