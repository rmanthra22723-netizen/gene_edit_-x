package com.helix.genomics.data.prefs

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.helix.genomics.BuildConfig
import com.helix.genomics.data.api.UserDto

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    var accessToken: String?
        get() = prefs.getString(KEY_ACCESS_TOKEN, null)
        set(value) {
            prefs.edit().putString(KEY_ACCESS_TOKEN, value).apply()
        }

    var refreshToken: String?
        get() = prefs.getString(KEY_REFRESH_TOKEN, null)
        set(value) {
            prefs.edit().putString(KEY_REFRESH_TOKEN, value).apply()
        }

    var user: UserDto?
        get() {
            val json = prefs.getString(KEY_USER, null) ?: return null
            return runCatching { gson.fromJson(json, UserDto::class.java) }.getOrNull()
        }
        set(value) {
            prefs.edit().putString(KEY_USER, value?.let(gson::toJson)).apply()
        }

    var supabaseUrl: String
        get() {
            val saved = prefs.getString(KEY_SUPABASE_URL, null)
            return if (saved.isNullOrBlank()) {
                ensureTrailingSlash(BuildConfig.DEFAULT_SUPABASE_URL)
            } else {
                ensureTrailingSlash(saved)
            }
        }
        set(value) {
            prefs.edit().putString(KEY_SUPABASE_URL, ensureTrailingSlash(value.trim())).apply()
        }

    var supabaseAnonKey: String
        get() {
            val saved = prefs.getString(KEY_SUPABASE_ANON_KEY, null)
            return if (saved.isNullOrBlank()) {
                BuildConfig.DEFAULT_SUPABASE_ANON_KEY.trim()
            } else {
                saved.trim()
            }
        }
        set(value) {
            prefs.edit().putString(KEY_SUPABASE_ANON_KEY, value.trim()).apply()
        }

    fun hasSupabaseKey(): Boolean = supabaseAnonKey.isNotBlank()

    fun isLoggedIn(): Boolean = !accessToken.isNullOrBlank() && user != null

    fun saveSession(accessToken: String, refreshToken: String?, user: UserDto) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putString(KEY_USER, gson.toJson(user))
            .apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER)
            .apply()
    }

    fun supabaseHost(): String =
        supabaseUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')

    private fun ensureTrailingSlash(url: String): String =
        if (url.endsWith("/")) url else "$url/"

    companion object {
        private const val PREFS_NAME = "helix_supabase_prefs"
        private const val KEY_ACCESS_TOKEN = "supabase_access_token"
        private const val KEY_REFRESH_TOKEN = "supabase_refresh_token"
        private const val KEY_USER = "supabase_user"
        private const val KEY_SUPABASE_URL = "supabase_url"
        private const val KEY_SUPABASE_ANON_KEY = "supabase_anon_key"
    }
}
