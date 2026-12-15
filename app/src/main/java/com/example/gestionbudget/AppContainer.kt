package com.example.gestionbudget

import android.content.Context
import com.example.gestionbudget.data.BillRepository
import com.example.gestionbudget.data.GoalRepository
import com.example.gestionbudget.notifications.BillReminders
import com.example.gestionbudget.data.ProfilePhotoStore
import com.example.gestionbudget.data.TransactionRepository
import com.example.gestionbudget.data.UserPreferencesRepository
import com.example.gestionbudget.data.accounts.AccountSwitcher
import com.example.gestionbudget.data.accounts.LocalSnapshotStore
import com.example.gestionbudget.data.sync.ProfileSync
import com.example.gestionbudget.data.local.AppDatabase
import com.example.gestionbudget.data.remote.AuthRepository
import com.example.gestionbudget.data.remote.SupabaseProvider
import com.example.gestionbudget.data.sync.SyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

/**
 * DEPENDENCY INJECTION, by hand.
 * Every long-lived object (database, Supabase client, repositories) is created ONCE, here,
 * and handed to whoever needs it. Nobody builds their own copy, so there is exactly one
 * database connection and one signed-in session in the whole app.
 *
 * Big apps use a library for this (Hilt/Koin). Doing it by hand first shows what those libraries do.
 */
class AppContainer(context: Context) {

    /** Lives as long as the app process: used for background work like syncing. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database = AppDatabase.create(context)
    val preferences = UserPreferencesRepository(context)
    val photoStore = ProfilePhotoStore(context)
    val snapshots = LocalSnapshotStore(context)
    private val profileSync = ProfileSync(preferences, photoStore)

    private val supabase = SupabaseProvider.create(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY)
    val auth = AuthRepository(supabase)

    // The repositories call sync.requestSync() after each change. `lazy` breaks the chicken-and-egg:
    // sync is only created the first time someone uses it.
    val sync: SyncManager by lazy {
        SyncManager(supabase, auth, database.transactionDao(), database.billDao(), database.goalDao(), preferences, appScope) { client, userId ->
            profileSync.sync(client, userId)
        }
    }

    val transactions = TransactionRepository(database.transactionDao(), onChanged = { sync.requestSync() })
    val bills = BillRepository(database.billDao(), onChanged = { sync.requestSync() })
    val goals = GoalRepository(database.goalDao(), onChanged = { sync.requestSync() })

    val accounts by lazy { AccountSwitcher(auth, sync, preferences, transactions, bills, goals, photoStore, snapshots) }

    init {
        appScope.launch {
            // One-time moves from the storage older versions of the app used.
            transactions.importLegacyFile(File(context.filesDir, "transactions.json"))
            bills.importLegacy(preferences.takeLegacyBills())
            // Monthly auto-savings: on the first launch of a new month, set the money aside.
            // Safe to run every time: each goal gets at most one automatic deposit per month.
            transactions.runAutoSavings(goals.goals.first(), transactions.transactions.first())
        }
        appScope.launch {
            // Keep the daily bill check scheduled (or cancelled) to match the setting.
            preferences.settings.map { it.notifications }.distinctUntilChanged().collect { on ->
                if (on) BillReminders.schedule(context) else BillReminders.cancel(context)
            }
        }
        appScope.launch {
            // Whenever someone signs in (or the saved session is restored at startup), catch up
            // with the server. distinctUntilChanged = only react when the user actually changes.
            auth.account.map { it?.userId }.distinctUntilChanged().collect { userId ->
                // During an account switch, the switcher syncs at the right moment itself.
                if (accounts.busy) return@collect
                if (userId != null) sync.syncNow() else sync.markSignedOut()
            }
        }
    }
}
