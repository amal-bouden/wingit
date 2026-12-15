package com.example.gestionbudget.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Who is signed in, if anyone. */
data class Account(val userId: String, val email: String?)

/**
 * Sign up / sign in / sign out with email + password, through Supabase Auth.
 * Supabase keeps the session (a signed token) on the phone and refreshes it by itself,
 * so the user stays signed in between launches.
 *
 * client is null when the app has no Supabase keys yet: everything still works offline.
 */
class AuthRepository(private val client: SupabaseClient?) {

    val isConfigured: Boolean get() = client != null

    /** Emits the current account (or null) and every change after that. */
    val account: Flow<Account?> = client?.auth?.sessionStatus?.map { status ->
        when (status) {
            is SessionStatus.Authenticated -> status.session.user?.let { Account(it.id, it.email) }
            else -> null
        }
    } ?: flowOf(null)

    fun currentUserId(): String? = client?.auth?.currentUserOrNull()?.id

    /** Returns null on success, or a human-readable error. */
    suspend fun signIn(email: String, password: String): String? = attempt {
        requireClient().auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signUp(email: String, password: String): String? = attempt {
        requireClient().auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    /** Signs out AND cancels the session on the server (the saved "stay signed in" key stops working). */
    suspend fun signOut() {
        runCatching { client?.auth?.signOut() }
    }

    /**
     * The long-lived key of the current session. Saving it lets us come back to this account
     * later without the password. Supabase replaces it with a new one now and then
     * ("rotation"), so we always read the latest one right before leaving an account.
     */
    /** Drops the session from this phone only. The server isn't told, so the account's saved key keeps working. */
    suspend fun detach() {
        runCatching { client?.auth?.clearSession() }
    }

    fun currentRefreshToken(): String? = client?.auth?.currentSessionOrNull()?.refreshToken

    /**
     * Switches to a remembered account: trades its refresh token for a fresh session and makes
     * that the current one. The previous account's session is simply replaced, NOT cancelled,
     * so its own saved key keeps working. Returns null on success, or an error.
     */
    suspend fun resumeSession(refreshToken: String): String? = attempt {
        val auth = requireClient().auth
        val session = auth.refreshSession(refreshToken)
        auth.importSession(session)
    }

    private fun requireClient(): SupabaseClient =
        client ?: error("Cloud sync isn't set up yet. Add your Supabase keys to local.properties.")

    private inline fun attempt(block: () -> Unit): String? = try {
        block()
        null
    } catch (e: Exception) {
        // Server messages can be long and technical; keep the first useful line.
        e.message?.lineSequence()?.firstOrNull { it.isNotBlank() }?.take(140) ?: "Something went wrong"
    }
}
