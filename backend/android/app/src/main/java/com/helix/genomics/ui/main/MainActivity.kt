package com.helix.genomics.ui.main

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.helix.genomics.HelixApp
import com.helix.genomics.R
import com.helix.genomics.data.api.AnalysisDto
import com.helix.genomics.data.api.ApiClient
import com.helix.genomics.data.api.DisorderDto
import com.helix.genomics.databinding.ActivityMainBinding
import com.helix.genomics.ui.auth.AuthActivity
import com.helix.genomics.ui.auth.SupabaseConfigDialog
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    var pendingConditionId: String? = null
    var pendingSequence: String? = null
    var pendingAnalysis: AnalysisDto? = null
    var cachedDisorders: List<DisorderDto> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        binding.tvEyebrow.setOnClickListener {
            SupabaseConfigDialog {
                Toast.makeText(this, "Supabase backend updated.", Toast.LENGTH_SHORT).show()
            }.show(supportFragmentManager, "supabase_config")
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_overview -> {
                    setHeader("GENOMIC WORKSPACE · SUPABASE", "Overview")
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.mainContainer, OverviewFragment())
                        .commit()
                    true
                }
                R.id.nav_analysis -> {
                    setHeader("SEQUENCE LAB · SUPABASE", "Sequence analysis")
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.mainContainer, AnalysisFragment())
                        .commit()
                    true
                }
                R.id.nav_variants -> {
                    setHeader("REFERENCE DB · SUPABASE", "Variant library")
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.mainContainer, VariantsFragment())
                        .commit()
                    true
                }
                R.id.nav_research -> {
                    setHeader("KNOWLEDGE · SUPABASE", "Research")
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.mainContainer, ResearchFragment())
                        .commit()
                    true
                }
                else -> false
            }
        }

        binding.btnProfile.setOnClickListener {
            ProfileDialogFragment().show(supportFragmentManager, "profile")
        }

        binding.btnLogout.setOnClickListener {
            confirmLogout()
        }

        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.nav_overview
        }
    }

    private fun setHeader(eyebrow: String, title: String) {
        binding.tvEyebrow.text = eyebrow
        binding.tvTitle.text = title
    }

    fun openAnalysisWith(conditionId: String, sequence: String) {
        pendingConditionId = conditionId
        pendingSequence = sequence
        pendingAnalysis = null
        binding.bottomNav.selectedItemId = R.id.nav_analysis
    }

    fun openAnalysisResult(analysis: AnalysisDto) {
        pendingConditionId = analysis.targetCondition
        pendingSequence = analysis.sequence
        pendingAnalysis = analysis
        binding.bottomNav.selectedItemId = R.id.nav_analysis
    }

    fun openVariantsTab() {
        binding.bottomNav.selectedItemId = R.id.nav_variants
    }

    fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("Log out of Helix?")
            .setMessage("Your analyses stay safely synced in Supabase PostgreSQL.")
            .setPositiveButton("Log out") { _, _ -> performLogout() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun performLogout() {
        val session = (application as HelixApp).sessionManager
        lifecycleScope.launch {
            runCatching { ApiClient.service.logout() }
            session.clearSession()
            Toast.makeText(this@MainActivity, "Signed out from Supabase.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this@MainActivity, AuthActivity::class.java))
            finish()
        }
    }
}
