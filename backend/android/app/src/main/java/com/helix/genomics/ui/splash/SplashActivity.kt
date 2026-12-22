package com.helix.genomics.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.helix.genomics.HelixApp
import com.helix.genomics.data.api.ApiClient
import com.helix.genomics.data.api.RefreshRequest
import com.helix.genomics.data.api.toUserDto
import com.helix.genomics.databinding.ActivitySplashBinding
import com.helix.genomics.ui.auth.AuthActivity
import com.helix.genomics.ui.main.MainActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val session = (application as HelixApp).sessionManager
        binding.tvSplashStatus.text = "Connecting to Supabase (${session.supabaseHost()})"

        lifecycleScope.launch {
            val minSplash = launch { delay(1200L) }
            val nextClass = if (session.hasSupabaseKey() && session.isLoggedIn()) {
                binding.tvSplashStatus.text = "Verifying Supabase session…"
                try {
                    val authUser = ApiClient.service.getAuthUser()
                    val profile = runCatching {
                        ApiClient.service.getProfile("eq.${authUser.id}").firstOrNull()
                    }.getOrNull()
                    session.user = authUser.toUserDto(profile)
                    MainActivity::class.java
                } catch (_: Exception) {
                    val refresh = session.refreshToken
                    if (!refresh.isNullOrBlank()) {
                        try {
                            val tokenRes = ApiClient.service.refreshToken(RefreshRequest(refresh))
                            val newAccess = tokenRes.accessToken
                            val newUser = tokenRes.user
                            if (!newAccess.isNullOrBlank() && newUser != null) {
                                session.saveSession(newAccess, tokenRes.refreshToken ?: refresh, newUser.toUserDto())
                                MainActivity::class.java
                            } else {
                                session.clearSession()
                                AuthActivity::class.java
                            }
                        } catch (_: Exception) {
                            session.clearSession()
                            AuthActivity::class.java
                        }
                    } else {
                        session.clearSession()
                        AuthActivity::class.java
                    }
                }
            } else {
                AuthActivity::class.java
            }
            minSplash.join()
            startActivity(Intent(this@SplashActivity, nextClass))
            finish()
        }
    }
}
