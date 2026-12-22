package com.helix.genomics.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.helix.genomics.HelixApp
import com.helix.genomics.R
import com.helix.genomics.databinding.ActivityAuthBinding
import com.helix.genomics.ui.main.MainActivity

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        updateSupabaseBadge()

        if (savedInstanceState == null) {
            showLogin()
        }

        binding.btnServerSettings.setOnClickListener {
            SupabaseConfigDialog {
                updateSupabaseBadge()
                Toast.makeText(this, "Supabase backend connected.", Toast.LENGTH_SHORT).show()
            }.show(supportFragmentManager, "supabase_config")
        }
    }

    fun updateSupabaseBadge() {
        val session = (application as HelixApp).sessionManager
        binding.btnServerSettings.text = if (session.hasSupabaseKey()) {
            "SUPABASE ✓"
        } else {
            "SUPABASE KEY"
        }
    }

    fun showLogin(prefillEmail: String? = null, successBanner: String? = null) {
        val fragment = LoginFragment.newInstance(prefillEmail, successBanner)
        supportFragmentManager.beginTransaction()
            .replace(R.id.authContainer, fragment)
            .commit()
    }

    fun showRegister() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.authContainer, RegisterFragment())
            .addToBackStack("register")
            .commit()
    }

    fun showForgotPassword() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.authContainer, ForgotPasswordFragment())
            .addToBackStack("forgot")
            .commit()
    }

    fun onAuthenticated() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
