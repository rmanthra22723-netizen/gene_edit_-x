package com.helix.genomics.data.api

import com.helix.genomics.data.prefs.SessionManager
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object ApiClient {
    private lateinit var sessionManager: SessionManager
    private var cachedBaseUrl: String? = null
    private var cachedKey: String? = null
    private var cachedService: HelixApiService? = null

    fun init(manager: SessionManager) {
        sessionManager = manager
    }

    val service: HelixApiService
        get() {
            val currentBase = sessionManager.supabaseUrl
            val currentKey = sessionManager.supabaseAnonKey
            val existing = cachedService
            if (existing != null && cachedBaseUrl == currentBase && cachedKey == currentKey) {
                return existing
            }
            val built = buildService(currentBase, currentKey)
            cachedBaseUrl = currentBase
            cachedKey = currentKey
            cachedService = built
            return built
        }

    fun buildTemporaryService(url: String, anonKey: String): HelixApiService {
        val normalized = if (url.endsWith("/")) url else "$url/"
        return buildService(normalized, anonKey.trim())
    }

    fun reset() {
        cachedBaseUrl = null
        cachedKey = null
        cachedService = null
    }

    private fun buildService(baseUrl: String, anonKey: String): HelixApiService {
        val authInterceptor = Interceptor { chain ->
            val request = chain.request()
            val path = request.url.encodedPath
            val isPublicAuthCall = path.endsWith("/settings") ||
                path.endsWith("/token") ||
                path.endsWith("/signup") ||
                path.endsWith("/recover") ||
                (request.method == "GET" && (path.endsWith("/disorders") || path.endsWith("/research_notes")))

            val token = if (isPublicAuthCall) {
                anonKey
            } else {
                sessionManager.accessToken?.takeIf { it.isNotBlank() } ?: anonKey
            }

            val builder = request.newBuilder()
                .addHeader("Accept", "application/json")
                .addHeader("apikey", anonKey)
            if (token.isNotBlank()) {
                builder.addHeader("Authorization", "Bearer $token")
            }
            chain.proceed(builder.build())
        }

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(HelixApiService::class.java)
    }

    fun readableError(throwable: Throwable): String {
        if (!sessionManager.hasSupabaseKey()) {
            return "Supabase anon key is not configured. Tap SUPABASE in the top bar to paste your key."
        }
        return when (throwable) {
            is HttpException -> {
                val body = throwable.response()?.errorBody()?.string()
                val raw = if (!body.isNullOrBlank()) {
                    runCatching {
                        val json = JSONObject(body)
                        listOf("msg", "error_description", "message", "error")
                            .map { json.optString(it) }
                            .firstOrNull { it.isNotBlank() }
                    }.getOrNull() ?: "Supabase error (${throwable.code()})"
                } else {
                    "Supabase error (${throwable.code()})"
                }
                when {
                    raw.contains("Email not confirmed", ignoreCase = true) ->
                        "Email not confirmed. Check your inbox or confirm your user in Supabase Dashboard → Authentication → Users."
                    raw.contains("42501") || raw.contains("permission denied", ignoreCase = true) ->
                        "Permission denied for Supabase table. Run the GRANT statements in supabase/schema.sql."
                    raw.contains("PGRST205") || raw.contains("Could not find the table", ignoreCase = true) ->
                        "Database tables not created yet. Run supabase/schema.sql in Supabase SQL Editor."
                    else -> raw
                }
            }
            is IOException -> "Cannot reach Supabase at ${sessionManager.supabaseHost()}. Check your internet connection."
            else -> throwable.message ?: "Something went wrong. Please try again."
        }
    }
}
