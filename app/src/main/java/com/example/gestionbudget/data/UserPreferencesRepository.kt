package com.example.gestionbudget.data

import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.example.gestionbudget.data.sync.SyncCursorStore
import kotlinx.coroutines.flow.first
import com.example.gestionbudget.data.accounts.SavedAccount
import com.example.gestionbudget.data.accounts.savedAccountsFromJson
import com.example.gestionbudget.data.accounts.toJson

// One DataStore file on the phone, named "user_settings". It survives closing the app.
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

/**
 * The only place that reads and writes saved data.
 * Screens never touch storage directly: they go through this class (via the ViewModel).
 */
class UserPreferencesRepository(private val context: Context) : SyncCursorStore {

    private object Keys {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val NAME = stringPreferencesKey("name")
        val GENDER = stringPreferencesKey("gender")
        val AGE = stringPreferencesKey("age_range")
        val OCCUPATION = stringPreferencesKey("occupation")
        val INCOME = stringPreferencesKey("income")
        val LIVING = stringPreferencesKey("living")
        val TRANSPORT = stringPreferencesKey("transport")
        val CATEGORIES = stringSetPreferencesKey("categories")
        val BILLS = stringSetPreferencesKey("bills")
        val THEME = stringPreferencesKey("theme")
        val LANGUAGE = stringPreferencesKey("language")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val LAST_VIBE = longPreferencesKey("last_vibe_seen")
        val PHOTO_VERSION = longPreferencesKey("photo_version")
        // Accounts remembered on this phone + which one is in use.
        val SAVED_ACCOUNTS = stringPreferencesKey("saved_accounts")
        val ACTIVE_ACCOUNT = stringPreferencesKey("active_account")
        // Profile sync bookkeeping: "dirty" = changed here, not uploaded yet.
        val PROFILE_DIRTY = booleanPreferencesKey("profile_dirty")
        val PROFILE_UPDATED = longPreferencesKey("profile_updated_at")
        val PHOTO_DIRTY = booleanPreferencesKey("photo_dirty")
        // The money plan (synced with the profile)
        val CURRENCY = stringPreferencesKey("currency")
        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")
        val CATEGORY_LIMITS = stringPreferencesKey("category_limits") // "COFFEE=40.0;DINING=150.0"
        val PAYDAY = intPreferencesKey("payday")
        val EXPECTED_INCOME = doublePreferencesKey("expected_income")
        // Phone-only
        val REMINDER_DAYS = intPreferencesKey("reminder_days")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val DEV_MODE = booleanPreferencesKey("dev_mode")
    }

    /** A Flow is a stream of values: every time the data changes, a new UserSettings comes out. */
    val settings: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            onboarded = p[Keys.ONBOARDED] ?: false,
            name = p[Keys.NAME] ?: "",
            gender = enumOrNull<Gender>(p[Keys.GENDER]),
            ageRange = enumOrNull<AgeRange>(p[Keys.AGE]),
            occupation = enumOrNull<Occupation>(p[Keys.OCCUPATION]),
            income = enumOrNull<IncomeRange>(p[Keys.INCOME]),
            living = enumOrNull<Living>(p[Keys.LIVING]),
            transport = enumOrNull<Transport>(p[Keys.TRANSPORT]),
            categories = (p[Keys.CATEGORIES] ?: emptySet())
                .mapNotNull { enumOrNull<ExpenseCategory>(it) }.toSet(),
            // bills now live in the Room database (see BillRepository).
            themeMode = enumOrNull<ThemeMode>(p[Keys.THEME]) ?: ThemeMode.SYSTEM,
            language = enumOrNull<AppLanguage>(p[Keys.LANGUAGE]) ?: AppLanguage.ENGLISH,
            notifications = p[Keys.NOTIFICATIONS] ?: false,
            lastVibeSeen = p[Keys.LAST_VIBE] ?: 0L,
            photoVersion = p[Keys.PHOTO_VERSION] ?: 0L,
            currency = enumOrNull<Currency>(p[Keys.CURRENCY]) ?: Currency.TND,
            monthlyBudget = p[Keys.MONTHLY_BUDGET],
            categoryLimits = decodeLimits(p[Keys.CATEGORY_LIMITS]),
            payday = p[Keys.PAYDAY],
            expectedIncome = p[Keys.EXPECTED_INCOME],
            reminderDays = p[Keys.REMINDER_DAYS] ?: 1,
            reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
            devMode = p[Keys.DEV_MODE] ?: false,
        )
    }

    /**
     * fromServer = true when the profile was just DOWNLOADED: then it's not "dirty"
     * (otherwise we'd upload it straight back).
     */
    suspend fun saveProfile(profile: UserSettings, fromServer: Boolean = false, updatedAt: Long = System.currentTimeMillis()) {
        context.dataStore.edit { p ->
            p[Keys.PROFILE_DIRTY] = !fromServer
            p[Keys.PROFILE_UPDATED] = updatedAt
            p[Keys.ONBOARDED] = true
            p[Keys.NAME] = profile.name.trim()
            p.putEnum(Keys.GENDER, profile.gender)
            p.putEnum(Keys.AGE, profile.ageRange)
            p.putEnum(Keys.OCCUPATION, profile.occupation)
            p.putEnum(Keys.INCOME, profile.income)
            p.putEnum(Keys.LIVING, profile.living)
            p.putEnum(Keys.TRANSPORT, profile.transport)
            p[Keys.CATEGORIES] = profile.categories.map { it.name }.toSet()
            writePlan(p, profile)
        }
    }

    /** Budget, limits, currency, payday: saved and marked for upload with the profile. */
    suspend fun savePlan(plan: UserSettings) {
        context.dataStore.edit { p ->
            writePlan(p, plan)
            p[Keys.PROFILE_DIRTY] = true
            p[Keys.PROFILE_UPDATED] = System.currentTimeMillis()
        }
    }

    private fun writePlan(p: MutablePreferences, plan: UserSettings) {
        p.putEnum(Keys.CURRENCY, plan.currency)
        p.putOrRemove(Keys.MONTHLY_BUDGET, plan.monthlyBudget?.takeIf { it > 0 })
        p[Keys.CATEGORY_LIMITS] = encodeLimits(plan.categoryLimits)
        p.putOrRemove(Keys.PAYDAY, plan.payday)
        p.putOrRemove(Keys.EXPECTED_INCOME, plan.expectedIncome?.takeIf { it > 0 })
    }

    suspend fun setReminderDays(days: Int) {
        context.dataStore.edit { it[Keys.REMINDER_DAYS] = days.coerceIn(0, 7) }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setDevMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEV_MODE] = enabled }
    }

    suspend fun setCategories(categories: Set<ExpenseCategory>) {
        context.dataStore.edit {
            it[Keys.CATEGORIES] = categories.map { c -> c.name }.toSet()
            it[Keys.PROFILE_DIRTY] = true
            it[Keys.PROFILE_UPDATED] = System.currentTimeMillis()
        }
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setNotifications(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun markVibeSeen(time: Long) {
        context.dataStore.edit { it[Keys.LAST_VIBE] = time }
    }

    suspend fun setPhotoVersion(version: Long, fromServer: Boolean = false) {
        context.dataStore.edit {
            it[Keys.PHOTO_VERSION] = version
            if (!fromServer) it[Keys.PHOTO_DIRTY] = true
        }
    }

    // ---- Profile sync ----

    suspend fun profileSyncState(): ProfileSyncState {
        val p = context.dataStore.data.first()
        return ProfileSyncState(
            settings = settings.first(),
            dirty = p[Keys.PROFILE_DIRTY] ?: false,
            updatedAt = p[Keys.PROFILE_UPDATED] ?: 0L,
            photoDirty = p[Keys.PHOTO_DIRTY] ?: false,
        )
    }

    suspend fun markProfileSynced() {
        context.dataStore.edit {
            it[Keys.PROFILE_DIRTY] = false
            it[Keys.PHOTO_DIRTY] = false
        }
    }

    // ---- Accounts remembered on this phone ----

    val savedAccounts: Flow<List<SavedAccount>> = context.dataStore.data.map { savedAccountsFromJson(it[Keys.SAVED_ACCOUNTS]) }
    val activeAccountKey: Flow<String?> = context.dataStore.data.map { it[Keys.ACTIVE_ACCOUNT] }

    /** Adds the account, or updates it if the same key is already saved. */
    suspend fun rememberAccount(account: SavedAccount) {
        context.dataStore.edit { p ->
            val others = savedAccountsFromJson(p[Keys.SAVED_ACCOUNTS]).filter { it.key != account.key }
            p[Keys.SAVED_ACCOUNTS] = (others + account).toJson()
            p[Keys.ACTIVE_ACCOUNT] = account.key
        }
    }

    suspend fun updateSavedAccount(key: String, change: (SavedAccount) -> SavedAccount) {
        context.dataStore.edit { p ->
            val list = savedAccountsFromJson(p[Keys.SAVED_ACCOUNTS])
            p[Keys.SAVED_ACCOUNTS] = list.map { if (it.key == key) change(it) else it }.toJson()
        }
    }

    suspend fun forgetAccount(key: String) {
        context.dataStore.edit { p ->
            p[Keys.SAVED_ACCOUNTS] = savedAccountsFromJson(p[Keys.SAVED_ACCOUNTS]).filter { it.key != key }.toJson()
            if (p[Keys.ACTIVE_ACCOUNT] == key) p.remove(Keys.ACTIVE_ACCOUNT)
        }
    }

    suspend fun setActiveAccount(key: String?) {
        context.dataStore.edit { if (key == null) it.remove(Keys.ACTIVE_ACCOUNT) else it[Keys.ACTIVE_ACCOUNT] = key }
    }

    /**
     * Forgets the CURRENT person's profile before another account moves in.
     * Phone-level choices (theme, language, notifications, saved accounts) stay.
     */
    suspend fun clearAccountData() {
        context.dataStore.edit { p ->
            listOf(Keys.ONBOARDED, Keys.NAME, Keys.GENDER, Keys.AGE, Keys.OCCUPATION, Keys.INCOME, Keys.LIVING,
                Keys.TRANSPORT, Keys.CATEGORIES, Keys.LAST_VIBE, Keys.PHOTO_VERSION, Keys.PROFILE_DIRTY,
                Keys.PROFILE_UPDATED, Keys.PHOTO_DIRTY, Keys.CURRENCY, Keys.MONTHLY_BUDGET, Keys.CATEGORY_LIMITS,
                Keys.PAYDAY, Keys.EXPECTED_INCOME).forEach { p.removeKey(it) }
            p.asMap().keys.toList().filter { it.name.startsWith("sync_cursor_") }.forEach { p.removeKey(it) }
        }
    }

    /**
     * Older versions stored bills here. Returns them once and removes them,
     * so they can be moved into the database.
     */
    suspend fun takeLegacyBills(): List<Bill> {
        var bills = emptyList<Bill>()
        context.dataStore.edit { p ->
            bills = (p[Keys.BILLS] ?: emptySet()).mapNotNull { decodeBill(it) }
            p.remove(Keys.BILLS)
        }
        return bills
    }

    // ---- Sync bookkeeping: the newest server change we already downloaded, per table ----

    override suspend fun syncCursor(table: String): Long =
        context.dataStore.data.first()[longPreferencesKey("sync_cursor_$table")] ?: 0L

    override suspend fun setSyncCursor(table: String, value: Long) {
        context.dataStore.edit { it[longPreferencesKey("sync_cursor_$table")] = value }
    }

    /** Deletes everything: the app goes back to the first-launch questions. */
    suspend fun reset() {
        context.dataStore.edit { it.clear() }
    }

    // Old format (DataStore can only store simple types): a Bill was saved as "id|name|amount|day".
    private fun decodeBill(raw: String): Bill? {
        val parts = raw.split("|")
        if (parts.size != 4) return null
        val amount = parts[2].toDoubleOrNull() ?: return null
        val day = parts[3].toIntOrNull() ?: return null
        return Bill(parts[0], parts[1], amount, day)
    }

    // remove() wants an exact key type; this lets us remove keys of mixed types from one list.
    @Suppress("UNCHECKED_CAST")
    private fun MutablePreferences.removeKey(key: Preferences.Key<*>) {
        remove(key as Preferences.Key<Any>)
    }

    private fun <T : Any> MutablePreferences.putOrRemove(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    private fun encodeLimits(limits: Map<ExpenseCategory, Double>) =
        limits.filterValues { it > 0 }.entries.joinToString(";") { "${it.key.name}=${it.value}" }

    private fun decodeLimits(raw: String?): Map<ExpenseCategory, Double> =
        raw.orEmpty().split(";").mapNotNull { part ->
            val (name, value) = part.split("=").takeIf { it.size == 2 } ?: return@mapNotNull null
            val category = enumOrNull<ExpenseCategory>(name) ?: return@mapNotNull null
            value.toDoubleOrNull()?.let { category to it }
        }.toMap()

    private fun <T : Enum<T>> MutablePreferences.putEnum(key: Preferences.Key<String>, value: T?) {
        if (value == null) remove(key) else this[key] = value.name
    }
}

/** Turns a saved text like "STUDENT" back into Occupation.STUDENT (or null if unknown). */
private inline fun <reified T : Enum<T>> enumOrNull(name: String?): T? =
    enumValues<T>().firstOrNull { it.name == name }

/** What the profile sync needs to know about the profile on this phone. */
data class ProfileSyncState(
    val settings: UserSettings,
    val dirty: Boolean,
    val updatedAt: Long,
    val photoDirty: Boolean,
)
