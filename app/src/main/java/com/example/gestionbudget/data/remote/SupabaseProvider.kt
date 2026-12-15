package com.example.gestionbudget.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

/**
 * Builds the ONE Supabase client the whole app shares.
 * "install" adds a feature module: Auth (accounts), Postgrest (reading/writing tables over HTTP)
 * and Storage (files, like profile photos).
 * Returns null if the keys are missing, so the app can run offline-only.
 */
object SupabaseProvider {
    fun create(url: String, anonKey: String): SupabaseClient? {
        if (url.isBlank() || anonKey.isBlank()) return null
        return createSupabaseClient(supabaseUrl = url, supabaseKey = anonKey) {
            install(Auth)
            install(Postgrest)
            install(Storage) // files: profile photos
        }
    }
}
