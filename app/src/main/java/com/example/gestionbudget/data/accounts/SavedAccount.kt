package com.example.gestionbudget.data.accounts

import com.example.gestionbudget.data.DemoPersona
import org.json.JSONArray
import org.json.JSONObject

/**
 * An account REMEMBERED on this phone, so switching to it is one tap (no password).
 *
 *  - Cloud account: [key] is the Supabase user id, and [refreshToken] is the long-lived key that
 *    lets us start a new session for it. It's like a "stay signed in" cookie in a browser.
 *  - Offline account: [key] is a local name ("local", "demo-amal"...). Its data is kept in a
 *    snapshot file on the phone (see LocalSnapshotStore) while another account is in use.
 */
data class SavedAccount(
    val key: String,
    val name: String,
    val email: String? = null,
    val persona: DemoPersona? = null,
    val cloud: Boolean = false,
    val refreshToken: String? = null,
    val lastUsed: Long = 0L,
)

/** The key for "whoever uses the app without an account" (offline profile). */
const val LOCAL_ACCOUNT_KEY = "local"

fun DemoPersona.offlineKey() = "demo-${name.lowercase()}"

// DataStore only stores simple values, so the list is saved as one JSON text.
internal fun List<SavedAccount>.toJson(): String = JSONArray().also { array ->
    forEach { a ->
        array.put(
            JSONObject()
                .put("key", a.key)
                .put("name", a.name)
                .put("email", a.email ?: JSONObject.NULL)
                .put("persona", a.persona?.name ?: JSONObject.NULL)
                .put("cloud", a.cloud)
                .put("refreshToken", a.refreshToken ?: JSONObject.NULL)
                .put("lastUsed", a.lastUsed)
        )
    }
}.toString()

internal fun savedAccountsFromJson(raw: String?): List<SavedAccount> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            SavedAccount(
                key = o.getString("key"),
                name = o.optString("name"),
                email = o.optNullableString("email"),
                persona = o.optNullableString("persona")?.let { p -> DemoPersona.entries.firstOrNull { it.name == p } },
                cloud = o.optBoolean("cloud"),
                refreshToken = o.optNullableString("refreshToken"),
                lastUsed = o.optLong("lastUsed"),
            )
        }
    }.getOrDefault(emptyList())
}

private fun JSONObject.optNullableString(name: String): String? =
    if (isNull(name)) null else optString(name).ifBlank { null }
