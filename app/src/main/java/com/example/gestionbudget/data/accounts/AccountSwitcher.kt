package com.example.gestionbudget.data.accounts

import com.example.gestionbudget.R
import com.example.gestionbudget.data.Txt
import com.example.gestionbudget.data.txt
import com.example.gestionbudget.data.BillRepository
import com.example.gestionbudget.data.DemoPersona
import com.example.gestionbudget.data.GoalRepository
import com.example.gestionbudget.data.ProfilePhotoStore
import com.example.gestionbudget.data.TransactionRepository
import com.example.gestionbudget.data.UserPreferencesRepository
import com.example.gestionbudget.data.remote.AuthRepository
import com.example.gestionbudget.data.sync.SyncManager
import com.example.gestionbudget.data.sync.SyncStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Moves the phone from one account to another, safely:
 *
 *  1. LEAVE the current account without losing anything:
 *     - cloud account: upload pending changes, keep its newest "stay signed in" key;
 *     - offline account: pack its data into a snapshot file.
 *  2. EMPTY the phone (database, profile, photo).
 *  3. ENTER the new account:
 *     - cloud: resume its session (or sign in) and download everything;
 *     - offline: unpack its snapshot (or create the demo person's story).
 *
 * All functions return null on success, or a message to show.
 */
class AccountSwitcher(
    private val auth: AuthRepository,
    private val sync: SyncManager,
    private val preferences: UserPreferencesRepository,
    private val transactions: TransactionRepository,
    private val bills: BillRepository,
    private val goals: GoalRepository,
    private val photoStore: ProfilePhotoStore,
    private val snapshots: LocalSnapshotStore,
) {
    private val mutex = Mutex() // two taps = still one switch at a time

    /**
     * True while switching. The app normally syncs as soon as someone signs in; during a switch
     * WE decide when to sync, so that one person's data never gets uploaded into another's account.
     */
    @Volatile
    var busy = false
        private set

    private suspend fun <T> exclusive(block: suspend () -> T): T = mutex.withLock {
        busy = true
        try {
            block()
        } finally {
            busy = false
        }
    }

    /** Opens a remembered account. */
    suspend fun switchTo(target: SavedAccount): Txt? = exclusive { switchInside(target) }

    private suspend fun switchInside(target: SavedAccount): Txt? {
        if (target.key == preferences.activeAccountKey.first() && (!target.cloud || auth.currentUserId() == target.key)) {
            return null // already here
        }
        if (target.cloud) {
            // Open the new session FIRST: if it fails, nothing on the phone has changed.
            val before = beforeSignIn()
            val error = target.refreshToken?.let { auth.resumeSession(it) } ?: "no saved session"
            if (error != null) {
                // The saved key expired (or was signed out elsewhere). Demo people know their password.
                val persona = target.persona
                    ?: return txt(R.string.error_saved_signin_expired, target.email ?: target.name)
                auth.signIn(persona.email, persona.password)?.let { return Txt.Plain(it) } // server message, as is
            }
            afterSignIn(before, adoptLocalData = false)
            finishCloudEntry(target.persona, target.email)
        } else {
            leaveCurrent()
            enterOffline(target.key, target.persona)
            preferences.rememberAccount(target.copy(lastUsed = System.currentTimeMillis()))
        }
        return null
    }

    /** One tap on a demo person: reuse their saved account if there is one, otherwise create it. */
    suspend fun openPersona(persona: DemoPersona): Txt? {
        val saved = preferences.savedAccounts.first().firstOrNull { it.persona == persona && it.cloud == auth.isConfigured }
        if (saved != null) return switchTo(saved)
        return exclusive<Txt?> {
            if (auth.isConfigured) {
                // First time on this phone: sign in, or create the account if it doesn't exist yet.
                val before = beforeSignIn()
                if (auth.signIn(persona.email, persona.password) != null) {
                    auth.signUp(persona.email, persona.password)?.let { return@exclusive Txt.Plain(it) }
                    if (auth.currentUserId() == null || auth.currentUserId() == before.userId) {
                        return@exclusive txt(R.string.error_confirm_email_on)
                    }
                }
                afterSignIn(before, adoptLocalData = false)
                finishCloudEntry(persona, persona.email)
            } else {
                leaveCurrent()
                val key = persona.offlineKey()
                enterOffline(key, persona)
                preferences.rememberAccount(SavedAccount(key, persona.displayName, persona = persona, lastUsed = System.currentTimeMillis()))
            }
            null
        }
    }

    sealed interface SignInResult {
        data object Success : SignInResult
        data object ConfirmEmail : SignInResult            // account created, waiting for the email link
        data class Error(val message: String) : SignInResult
    }

    /**
     * Email + password. We sign in FIRST and only then put the previous account away,
     * so a typo in the password never empties the phone.
     * If nobody was signed in, the data already on the phone is ADOPTED by the account
     * (that's how you back up what you did before creating an account).
     */
    suspend fun signInWithPassword(email: String, password: String, createAccount: Boolean): SignInResult = exclusive {
        val before = beforeSignIn()
        val error = if (createAccount) auth.signUp(email, password) else auth.signIn(email, password)
        when {
            error != null -> SignInResult.Error(error)
            auth.currentUserId() == null || auth.currentUserId() == before.userId -> SignInResult.ConfirmEmail
            else -> {
                val adopt = before.userId == null && (before.key == null || before.key == LOCAL_ACCOUNT_KEY)
                afterSignIn(before, adoptLocalData = adopt)
                if (adopt) preferences.forgetAccount(LOCAL_ACCOUNT_KEY)
                finishCloudEntry(null, email.trim())
                SignInResult.Success
            }
        }
    }

    /** What we need to remember about the account in use, right before a new sign-in replaces it. */
    private class Before(val key: String?, val userId: String?, val refreshToken: String?)

    private suspend fun beforeSignIn(): Before {
        val userId = auth.currentUserId()
        if (userId != null) sync.syncNow() // upload the current cloud account's last changes
        return Before(preferences.activeAccountKey.first(), userId, auth.currentRefreshToken())
    }

    private suspend fun afterSignIn(before: Before, adoptLocalData: Boolean) {
        when {
            before.userId != null -> preferences.updateSavedAccount(before.userId) { it.copy(refreshToken = before.refreshToken ?: it.refreshToken) }
            !adoptLocalData -> packOffline(before.key ?: LOCAL_ACCOUNT_KEY)
        }
        if (!adoptLocalData) wipePhone()
    }

    /** Signs out for good: the account is also removed from this phone's list. */
    suspend fun signOutAndForget() = exclusive {
        val key = preferences.activeAccountKey.first()
        sync.syncNow() // last chance to upload
        auth.signOut()
        wipePhone()
        if (key != null) preferences.forgetAccount(key)
    }

    /** Removes a remembered account that is NOT the current one. */
    suspend fun forget(account: SavedAccount) {
        preferences.forgetAccount(account.key)
        snapshots.delete(account.key)
    }

    // -----------------------------------------------------------------------------------------

    private suspend fun leaveCurrent() {
        val currentKey = preferences.activeAccountKey.first()
        val signedInId = auth.currentUserId()
        if (signedInId != null) {
            sync.syncNow()
            if (sync.status.value is SyncStatus.Failed) {
                // Offline right now: unsent changes would be lost, so keep a local copy as well.
                packOffline(signedInId)
            }
            val token = auth.currentRefreshToken()
            preferences.updateSavedAccount(signedInId) { it.copy(refreshToken = token ?: it.refreshToken) }
            auth.detach() // forget the session on this phone WITHOUT cancelling it, so the saved key still works
        } else {
            packOffline(currentKey ?: LOCAL_ACCOUNT_KEY)
        }
        wipePhone()
    }

    /** Saves the offline account currently on the phone into its snapshot file. */
    private suspend fun packOffline(key: String) {
        val profile = preferences.settings.first()
        val txs = transactions.transactions.first()
        val billList = bills.bills.first()
        val goalList = goals.goals.first()
        if (!profile.onboarded && txs.isEmpty() && billList.isEmpty() && goalList.isEmpty()) return // nothing worth saving
        snapshots.save(key, AccountSnapshot(profile, txs, billList, goalList, photoStore.readBytes()))
        if (key == LOCAL_ACCOUNT_KEY && profile.onboarded) {
            val existing = preferences.savedAccounts.first().firstOrNull { it.key == key }
            preferences.rememberAccount(SavedAccount(key, profile.name.ifBlank { "Me" }, lastUsed = existing?.lastUsed ?: System.currentTimeMillis()))
        }
    }

    /** Empties the phone. Signing in again downloads everything back. */
    private suspend fun wipePhone() {
        sync.clearLocalAccountData()
        preferences.clearAccountData()
        photoStore.delete()
        preferences.setActiveAccount(null)
    }

    private suspend fun enterOffline(key: String, persona: DemoPersona?) {
        val snapshot = snapshots.load(key)
        when {
            snapshot != null -> {
                transactions.restore(snapshot.transactions)
                snapshot.bills.forEach { bills.save(it) }
                snapshot.goals.forEach { goals.save(it) }
                snapshot.photo?.let { photoStore.writeBytes(it); preferences.setPhotoVersion(System.currentTimeMillis(), fromServer = true) }
                preferences.saveProfile(snapshot.profile, fromServer = true)
            }
            persona != null -> seedPersona(persona)
        }
        preferences.setActiveAccount(key)
    }

    private suspend fun finishCloudEntry(persona: DemoPersona?, email: String?) {
        val userId = auth.currentUserId() ?: return
        sync.syncNow() // downloads history, bills, profile and photo
        if (persona != null && transactions.transactions.first().isEmpty()) {
            seedPersona(persona)
            sync.syncNow() // and uploads the brand-new story
        }
        val profile = preferences.settings.first()
        preferences.rememberAccount(
            SavedAccount(
                key = userId,
                name = profile.name.ifBlank { persona?.displayName ?: email?.substringBefore('@') ?: "Account" },
                email = email,
                persona = persona,
                cloud = true,
                refreshToken = auth.currentRefreshToken(),
                lastUsed = System.currentTimeMillis(),
            )
        )
    }

    private suspend fun seedPersona(persona: DemoPersona) {
        val now = System.currentTimeMillis()
        transactions.restore(persona.generateTransactions(now))
        persona.bills.forEach { bills.save(it) }
        persona.goalsAt(now).forEach { goals.save(it) }
        preferences.saveProfile(persona.profile)
    }
}
