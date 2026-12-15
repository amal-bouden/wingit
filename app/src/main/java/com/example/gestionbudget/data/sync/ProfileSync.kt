package com.example.gestionbudget.data.sync

import com.example.gestionbudget.data.Currency
import com.example.gestionbudget.data.AgeRange
import com.example.gestionbudget.data.ExpenseCategory
import com.example.gestionbudget.data.Gender
import com.example.gestionbudget.data.IncomeRange
import com.example.gestionbudget.data.Living
import com.example.gestionbudget.data.Occupation
import com.example.gestionbudget.data.ProfilePhotoStore
import com.example.gestionbudget.data.Transport
import com.example.gestionbudget.data.UserPreferencesRepository
import com.example.gestionbudget.data.UserSettings
import com.example.gestionbudget.data.remote.RemoteProfile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage

/**
 * Syncs the profile (one row in "profiles") and the profile photo (one file in Storage).
 *
 * Simpler than transactions, because there's only ONE profile per person:
 *  - changed on this phone and not uploaded yet ("dirty")  -> upload it
 *  - otherwise, the server has a newer one                  -> download it
 *  - the server has none yet (brand-new account)            -> upload ours
 *
 * Photos go to Supabase STORAGE (made for files), not to the database (made for rows).
 * Path: avatars/<user id>/avatar.jpg, protected by Storage policies in schema.sql.
 */
class ProfileSync(
    private val preferences: UserPreferencesRepository,
    private val photoStore: ProfilePhotoStore,
) {
    suspend fun sync(client: SupabaseClient, userId: String) {
        val local = preferences.profileSyncState()
        val remote = client.from(TABLE).select { filter { eq("user_id", userId) } }.decodeSingleOrNull<RemoteProfile>()
        val bucket = client.storage.from(BUCKET)
        val photoPath = "$userId/avatar.jpg"

        val mustUpload = local.dirty || local.photoDirty || (remote == null && local.settings.onboarded)
        if (mustUpload) {
            // The photo first, so the profile row never points at a photo that isn't there yet.
            if (local.photoDirty) {
                val bytes = photoStore.readBytes()
                if (bytes != null) bucket.upload(photoPath, bytes) { upsert = true }
                else runCatching { bucket.delete(photoPath) }
            }
            if (local.settings.onboarded) {
                client.from(TABLE).upsert(local.settings.toRemote(userId, local.updatedAt.coerceAtLeast(1L)))
            }
            preferences.markProfileSynced()
        } else if (remote != null && remote.updatedAt > local.updatedAt) {
            preferences.saveProfile(remote.toSettings(), fromServer = true, updatedAt = remote.updatedAt)
        }

        // Photo download: the server says a different photo version than the one we have.
        if (!local.photoDirty && remote != null && remote.photoVersion != local.settings.photoVersion) {
            if (remote.photoVersion == 0L) {
                photoStore.delete()
            } else {
                photoStore.writeBytes(bucket.downloadAuthenticated(photoPath))
            }
            preferences.setPhotoVersion(remote.photoVersion, fromServer = true)
        }
    }

    private fun UserSettings.toRemote(userId: String, updatedAt: Long) = RemoteProfile(
        userId = userId,
        name = name,
        gender = gender?.name,
        ageRange = ageRange?.name,
        occupation = occupation?.name,
        income = income?.name,
        living = living?.name,
        transport = transport?.name,
        categories = categories.map { it.name },
        photoVersion = photoVersion,
        currency = currency.name,
        monthlyBudget = monthlyBudget,
        categoryLimits = categoryLimits.mapKeys { it.key.name },
        payday = payday,
        expectedIncome = expectedIncome,
        updatedAt = updatedAt,
    )

    private fun RemoteProfile.toSettings() = UserSettings(
        onboarded = true,
        name = name,
        gender = enumOf<Gender>(gender),
        ageRange = enumOf<AgeRange>(ageRange),
        occupation = enumOf<Occupation>(occupation),
        income = enumOf<IncomeRange>(income),
        living = enumOf<Living>(living),
        transport = enumOf<Transport>(transport),
        categories = categories.mapNotNull { enumOf<ExpenseCategory>(it) }.toSet(),
        currency = enumOf<Currency>(currency) ?: Currency.TND,
        monthlyBudget = monthlyBudget,
        categoryLimits = categoryLimits.mapNotNull { (k, v) -> enumOf<ExpenseCategory>(k)?.let { it to v } }.toMap(),
        payday = payday,
        expectedIncome = expectedIncome,
    )

    private companion object {
        const val TABLE = "profiles"
        const val BUCKET = "avatars"
    }
}

private inline fun <reified T : Enum<T>> enumOf(name: String?): T? = enumValues<T>().firstOrNull { it.name == name }
