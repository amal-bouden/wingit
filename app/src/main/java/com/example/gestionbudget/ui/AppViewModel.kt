package com.example.gestionbudget.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestionbudget.GestionBudgetApplication
import com.example.gestionbudget.R
import com.example.gestionbudget.data.Txt
import com.example.gestionbudget.data.txt
import com.example.gestionbudget.data.AppLanguage
import com.example.gestionbudget.data.Bill
import com.example.gestionbudget.data.Currency
import com.example.gestionbudget.data.Goal
import com.example.gestionbudget.data.IncomeSource
import com.example.gestionbudget.data.goalProgress
import com.example.gestionbudget.data.money
import com.example.gestionbudget.data.DemoPersona
import com.example.gestionbudget.data.ExpenseCategory
import com.example.gestionbudget.data.ThemeMode
import com.example.gestionbudget.data.Transaction
import com.example.gestionbudget.data.UserSettings
import com.example.gestionbudget.data.accounts.AccountSwitcher
import com.example.gestionbudget.data.accounts.SavedAccount
import com.example.gestionbudget.data.remote.Account
import com.example.gestionbudget.data.sync.SyncStatus
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The ViewModel sits between the screens and the data.
 * It survives screen rotation, exposes the current state, and receives user actions.
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    // The ViewModel doesn't BUILD its dependencies, it receives them from the shared container.
    private val container = (application as GestionBudgetApplication).container
    private val preferences = container.preferences
    private val transactionRepository = container.transactions
    private val billRepository = container.bills
    private val goalRepository = container.goals
    private val photoStore = container.photoStore
    private val auth = container.auth
    private val sync = container.sync
    private val accounts = container.accounts

    /**
     * null while the saved data is still loading (a few milliseconds at startup).
     * combine = merge two live sources into one: the profile (DataStore) and the bills (Room).
     * Screens keep reading settings.bills like before and never know where bills come from.
     */
    val settings: StateFlow<UserSettings?> = combine(preferences.settings, billRepository.bills) { prefs, bills ->
        prefs.copy(bills = bills)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val transactions: StateFlow<List<Transaction>> = transactionRepository.transactions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Savings goals, oldest first (the order you created them). */
    val goals: StateFlow<List<Goal>> = goalRepository.goals
        .map { list -> list.sortedBy { it.createdAt } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val currency: Currency get() = settings.value?.currency ?: Currency.TND

    /** Which part of the Plan tab is open. Lives here so Home can open "Bills" or "Goals" directly. */
    val planSection = MutableStateFlow(com.example.gestionbudget.ui.plan.PlanSection.BUDGET)

    // ---- Account & sync ----
    val cloudConfigured: Boolean get() = auth.isConfigured
    val account: StateFlow<Account?> = auth.account.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val syncStatus: StateFlow<SyncStatus> = sync.status

    /** Accounts remembered on this phone, most recently used first. */
    val savedAccounts: StateFlow<List<SavedAccount>> = preferences.savedAccounts
        .map { list -> list.sortedByDescending { it.lastUsed } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val activeAccountKey: StateFlow<String?> = preferences.activeAccountKey.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Key of the account being opened right now (for spinners), or null. */
    private val _switchingTo = MutableStateFlow<String?>(null)
    val switchingTo: StateFlow<String?> = _switchingTo.asStateFlow()

    /**
     * STATE vs EVENTS: settings is "state" (always has a current value, shown continuously).
     * A message is an "event": it must be shown exactly once, then it's gone.
     * A Channel delivers each item to one receiver, once, which is perfect for events.
     */
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()

    private fun notify(message: UiMessage) {
        _messages.trySend(message)
    }

    // viewModelScope.launch runs the save in the background so the UI never freezes.
    fun saveProfile(profile: UserSettings, isEditing: Boolean) = viewModelScope.launch {
        preferences.saveProfile(profile)
        sync.requestSync() // the profile travels to the cloud too
        // Keep the name in the saved-accounts list in step with the profile.
        activeAccountKey.value?.let { key -> preferences.updateSavedAccount(key) { it.copy(name = profile.name.trim().ifBlank { it.name }) } }
        notify(UiMessage(if (isEditing) txt(R.string.msg_profile_saved) else txt(R.string.msg_welcome, profile.name.trim())))
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { preferences.setTheme(mode) }
    fun setLanguage(language: AppLanguage) = viewModelScope.launch { preferences.setLanguage(language) }

    fun setNotifications(enabled: Boolean) = viewModelScope.launch {
        preferences.setNotifications(enabled)
        if (enabled) notify(UiMessage(txt(R.string.msg_reminders_on)))
    }

    fun notificationsDenied() = notify(
        UiMessage(txt(R.string.msg_notifications_blocked), MessageTone.ERROR)
    )

    fun setProfilePhoto(uri: Uri) = viewModelScope.launch {
        if (photoStore.save(uri)) {
            preferences.setPhotoVersion(System.currentTimeMillis())
            sync.requestSync()
            notify(UiMessage(txt(R.string.msg_photo_updated)))
        } else {
            notify(UiMessage(txt(R.string.msg_photo_error), MessageTone.ERROR))
        }
    }

    fun removeProfilePhoto() = viewModelScope.launch {
        photoStore.delete()
        preferences.setPhotoVersion(0L)
        sync.requestSync()
        notify(UiMessage(txt(R.string.msg_photo_removed), MessageTone.INFO))
    }

    fun addBill(name: String, amount: Double, dueDay: Int, category: ExpenseCategory?) = viewModelScope.launch {
        billRepository.add(name, amount, dueDay, category)
        notify(UiMessage(txt(R.string.msg_bill_added, name.trim())))
    }

    fun updateBill(bill: Bill) = viewModelScope.launch {
        billRepository.save(bill.copy(name = bill.name.trim()))
        notify(UiMessage(txt(R.string.msg_bill_saved, bill.name.trim())))
    }

    /** Records this month's payment. It shows up in your history as a normal expense. */
    fun payBill(bill: Bill, amount: Double = bill.amount) = viewModelScope.launch {
        transactionRepository.payBill(bill, amount)
        notify(
            UiMessage(txt(R.string.msg_bill_paid, bill.name, currency.money(amount)), actionLabel = txt(R.string.undo)) {
                viewModelScope.launch { transactionRepository.unpayBill(bill.id) }
            }
        )
    }

    fun unpayBill(bill: Bill) = viewModelScope.launch {
        transactionRepository.unpayBill(bill.id)
        notify(UiMessage(txt(R.string.msg_bill_unpaid, bill.name), MessageTone.INFO))
    }

    fun removeBill(id: String) = viewModelScope.launch {
        val bill = settings.value?.bills?.firstOrNull { it.id == id } ?: return@launch
        billRepository.remove(id)
        notify(
            UiMessage(txt(R.string.msg_removed, bill.name), MessageTone.INFO, actionLabel = txt(R.string.undo)) {
                viewModelScope.launch { billRepository.save(bill) } // same id, so it simply comes back
            }
        )
    }

    fun markVibeSeen() = viewModelScope.launch { preferences.markVibeSeen(System.currentTimeMillis()) }

    fun toggleCategory(category: ExpenseCategory) = viewModelScope.launch {
        val current = settings.value?.categories ?: emptySet()
        preferences.setCategories(if (category in current) current - category else current + category)
        sync.requestSync()
    }

    fun addTransaction(amount: Double, isIncome: Boolean, category: ExpenseCategory?, note: String, timestamp: Long, source: IncomeSource? = null) =
        viewModelScope.launch {
            transactionRepository.add(amount, isIncome, category, note, timestamp, source)
            notify(UiMessage(txt(if (isIncome) R.string.msg_income_added else R.string.msg_expense_added, currency.money(amount))))
            limitWarning(isIncome, category, amount, timestamp)
        }

    /** Saves an edited entry. Undo puts the previous version back. */
    fun updateTransaction(tx: Transaction) = viewModelScope.launch {
        val before = transactions.value.firstOrNull { it.id == tx.id }
        val clean = if (tx.isIncome) tx.copy(category = null) else tx.copy(source = null)
        transactionRepository.update(clean)
        notify(UiMessage(txt(R.string.msg_entry_saved), actionLabel = before?.let { txt(R.string.undo) }) {
            if (before != null) restore(listOf(before))
        })
    }

    /** Payday card: one tap logs the expected salary. */
    fun logPayday(amount: Double) = viewModelScope.launch {
        transactionRepository.add(amount, true, null, "", System.currentTimeMillis(), IncomeSource.SALARY)
        notify(UiMessage(txt(R.string.msg_payday_logged, currency.money(amount))))
    }

    /**
     * A friendly heads-up when an expense pushes a category past its limit.
     * Only says it once: when the line is crossed, not for every coffee after that.
     */
    private fun limitWarning(isIncome: Boolean, category: ExpenseCategory?, amount: Double, timestamp: Long) {
        if (isIncome || category == null) return
        val s = settings.value ?: return
        val limit = s.categoryLimits[category] ?: return
        val (start, end) = com.example.gestionbudget.data.monthRange(System.currentTimeMillis())
        if (timestamp !in start until end) return
        // The list may not include the new entry yet, so add it by hand.
        val before = transactions.value.filter { it.isExpense && it.category == category && it.timestamp in start until end }.sumOf { it.amount }
        val after = before + amount
        if (before <= limit && after > limit) {
            notify(UiMessage(txt(R.string.msg_limit_crossed, txt(category.label), currency.money(after - limit)), MessageTone.ERROR))
        } else if (before < limit * 0.8 && after >= limit * 0.8 && after <= limit) {
            notify(UiMessage(txt(R.string.msg_limit_close, txt(category.label), currency.money(limit - after)), MessageTone.INFO))
        }
    }

    fun removeTransaction(id: String) = viewModelScope.launch {
        val tx = transactions.value.firstOrNull { it.id == id } ?: return@launch
        transactionRepository.remove(id)
        notify(UiMessage(txt(R.string.msg_entry_deleted), MessageTone.INFO, actionLabel = txt(R.string.undo)) { restore(listOf(tx)) })
    }

    fun clearTransactions() = viewModelScope.launch {
        val backup = transactions.value
        if (backup.isEmpty()) return@launch
        transactionRepository.clear()
        notify(UiMessage(txt(R.string.msg_entries_cleared, backup.size), MessageTone.INFO, actionLabel = txt(R.string.undo)) { restore(backup) })
    }

    private fun restore(items: List<Transaction>) = viewModelScope.launch { transactionRepository.restore(items) }

    // ---- The money plan ----

    /** Saves budget, limits, payday and currency together (they travel to the cloud with the profile). */
    fun savePlan(change: (UserSettings) -> UserSettings) = viewModelScope.launch {
        val current = preferences.settings.first()
        preferences.savePlan(change(current))
        sync.requestSync()
    }

    fun setCurrency(currency: Currency) = savePlan { it.copy(currency = currency) }

    fun setCategoryLimit(category: ExpenseCategory, limit: Double?) = savePlan {
        it.copy(categoryLimits = if (limit == null || limit <= 0) it.categoryLimits - category else it.categoryLimits + (category to limit))
    }

    fun setReminderDays(days: Int) = viewModelScope.launch { preferences.setReminderDays(days) }
    fun setReduceMotion(enabled: Boolean) = viewModelScope.launch { preferences.setReduceMotion(enabled) }

    fun setDevMode(enabled: Boolean) = viewModelScope.launch {
        preferences.setDevMode(enabled)
        notify(UiMessage(txt(if (enabled) R.string.msg_dev_on else R.string.msg_dev_off), MessageTone.INFO))
    }

    // ---- Savings goals ----

    fun saveGoal(goal: Goal?, name: String, target: Double, deadline: Long?, monthlyAuto: Double) = viewModelScope.launch {
        if (goal == null) {
            goalRepository.add(name, target, deadline, monthlyAuto)
            notify(UiMessage(txt(R.string.msg_goal_created, name.trim())))
        } else {
            goalRepository.save(goal.copy(name = name, target = target, deadline = deadline, monthlyAuto = monthlyAuto))
            notify(UiMessage(txt(R.string.msg_goal_saved, name.trim())))
        }
    }

    /**
     * Deleting a goal also deletes its deposits, which gives that money back to "left to spend".
     * Undo brings both back.
     */
    fun removeGoal(goal: Goal) = viewModelScope.launch {
        val transfers = transactions.value.filter { it.goalId == goal.id }
        goalRepository.remove(goal.id)
        transactionRepository.removeGoalTransfers(goal.id)
        notify(UiMessage(txt(R.string.msg_removed, goal.name), MessageTone.INFO, actionLabel = txt(R.string.undo)) {
            viewModelScope.launch {
                goalRepository.save(goal)
                transactionRepository.restore(transfers)
            }
        })
    }

    /** Puts money into a goal, or takes some back out. Returns false if you try to take out more than is in it. */
    fun moveMoney(goal: Goal, amount: Double, withdraw: Boolean) = viewModelScope.launch {
        val before = goalProgress(goal, transactions.value)
        if (withdraw && amount > before.saved + 0.001) {
            notify(UiMessage(txt(R.string.msg_goal_not_enough, currency.money(before.saved)), MessageTone.ERROR))
            return@launch
        }
        transactionRepository.transfer(goal, amount, withdraw)
        when {
            !withdraw && !before.reached && amount >= before.remaining ->
                notify(UiMessage(txt(R.string.msg_goal_reached, goal.name)))
            withdraw -> notify(UiMessage(txt(R.string.msg_goal_withdrawn, currency.money(amount), goal.name), MessageTone.INFO))
            else -> notify(UiMessage(txt(R.string.msg_goal_deposited, currency.money(amount), goal.name)))
        }
    }

    /** CSV export: written to the file the user picked in the system "Save as" screen. */
    fun exportCsv(uri: Uri, items: List<Transaction>) = viewModelScope.launch {
        val ok = com.example.gestionbudget.data.CsvExport.write(getApplication(), uri, items, settings.value?.bills ?: emptyList(), goals.value)
        notify(
            if (ok) UiMessage(txt(R.string.msg_export_done, items.size))
            else UiMessage(txt(R.string.msg_export_failed), MessageTone.ERROR)
        )
    }

    fun loadDemoData() = viewModelScope.launch {
        transactionRepository.seedDemo(settings.value?.categories ?: emptySet())
        notify(UiMessage(txt(R.string.msg_demo_loaded)))
    }

    fun reset() = viewModelScope.launch {
        if (account.value != null) {
            auth.signOut()
            sync.clearLocalAccountData()
        } else {
            transactionRepository.clear()
        }
        preferences.reset() // also forgets the saved accounts
        container.snapshots.deleteAll()
        photoStore.delete()
    }

    /** Signs in (or creates the account). The result arrives as a snackbar. */
    fun authenticate(email: String, password: String, createAccount: Boolean, onDone: (success: Boolean, hasProfile: Boolean) -> Unit) =
        viewModelScope.launch {
            val result = accounts.signInWithPassword(email, password, createAccount)
            when (result) {
                is AccountSwitcher.SignInResult.Error -> notify(UiMessage(Txt.Plain(result.message), MessageTone.ERROR)) // server text, as is
                AccountSwitcher.SignInResult.ConfirmEmail ->
                    notify(UiMessage(txt(R.string.msg_confirm_email), MessageTone.INFO))
                AccountSwitcher.SignInResult.Success -> notify(UiMessage(txt(R.string.msg_signed_in)))
            }
            onDone(result == AccountSwitcher.SignInResult.Success, hasProfile())
        }

    /** One tap on Amal or Wiem: their saved account, or a new one with their story. */
    fun useDemoPersona(persona: DemoPersona, onDone: (success: Boolean, hasProfile: Boolean) -> Unit) = viewModelScope.launch {
        _switchingTo.value = persona.name
        val error = accounts.openPersona(persona)
        _switchingTo.value = null
        if (error != null) notify(UiMessage(error, MessageTone.ERROR))
        else notify(UiMessage(txt(R.string.msg_persona, persona.displayName, txt(persona.role))))
        onDone(error == null, hasProfile())
    }

    /** One tap on a remembered account. */
    fun switchAccount(target: SavedAccount, onDone: (success: Boolean, hasProfile: Boolean) -> Unit = { _, _ -> }) = viewModelScope.launch {
        _switchingTo.value = target.key
        val error = accounts.switchTo(target)
        _switchingTo.value = null
        if (error != null) notify(UiMessage(error, MessageTone.ERROR))
        else notify(UiMessage(txt(R.string.msg_switched, target.name)))
        onDone(error == null, hasProfile())
    }

    /** Read straight from storage (not the StateFlow, which may be a few milliseconds behind). */
    private suspend fun hasProfile(): Boolean = preferences.settings.first().onboarded

    fun forgetAccount(target: SavedAccount) = viewModelScope.launch {
        accounts.forget(target)
        notify(UiMessage(txt(R.string.msg_account_forgotten, target.name), MessageTone.INFO))
    }

    fun signOut() = viewModelScope.launch {
        accounts.signOutAndForget()
        notify(UiMessage(txt(R.string.msg_signed_out), MessageTone.INFO))
    }

    fun syncNow() = viewModelScope.launch {
        sync.syncNow()
        (sync.status.value as? SyncStatus.Failed)?.let { notify(UiMessage(txt(R.string.msg_sync_failed, it.message), MessageTone.ERROR)) }
    }
}
