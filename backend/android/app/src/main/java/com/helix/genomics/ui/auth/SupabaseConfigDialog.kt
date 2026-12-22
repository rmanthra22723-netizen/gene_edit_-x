package com.helix.genomics.ui.auth

import android.app.Dialog
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import com.helix.genomics.HelixApp
import com.helix.genomics.R
import com.helix.genomics.data.api.ApiClient
import com.helix.genomics.databinding.DialogSupabaseConfigBinding
import kotlinx.coroutines.launch

class SupabaseConfigDialog(
    private val onSaved: (() -> Unit)? = null
) : DialogFragment() {

    private var _binding: DialogSupabaseConfigBinding? = null
    private val binding get() = _binding!!

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogSupabaseConfigBinding.inflate(layoutInflater)
        val session = (requireActivity().application as HelixApp).sessionManager

        binding.etSupabaseUrl.setText(session.supabaseUrl.trimEnd('/'))
        binding.etSupabaseKey.setText(session.supabaseAnonKey)

        binding.btnTestAndSave.setOnClickListener {
            val url = binding.etSupabaseUrl.text?.toString()?.trim().orEmpty().trimEnd('/')
            val key = binding.etSupabaseKey.text?.toString()?.trim().orEmpty()

            if (!url.startsWith("https://") && !url.startsWith("http://")) {
                showAlert("Enter a valid Supabase URL starting with https://", isError = true)
                return@setOnClickListener
            }
            if (key.isBlank()) {
                showAlert("Please paste your Supabase anon or publishable key.", isError = true)
                return@setOnClickListener
            }

            binding.btnTestAndSave.isEnabled = false
            binding.btnTestAndSave.text = "Testing connection…"
            binding.tvConfigAlert.visibility = View.GONE

            lifecycleScope.launch {
                val tempService = ApiClient.buildTemporaryService(url, key)
                // Step 1: Verify Auth endpoint & API key
                val authOk = runCatching {
                    val res = tempService.getAuthSettings()
                    if (!res.isSuccessful) error("Supabase Auth returned HTTP ${res.code()}.")
                }
                if (authOk.isFailure) {
                    showAlert(authOk.exceptionOrNull()?.message ?: "Cannot reach Supabase Auth.", isError = true)
                    resetButton()
                    return@launch
                }

                // Save valid URL/key now that Auth responded
                session.supabaseUrl = url
                session.supabaseAnonKey = key
                ApiClient.reset()

                // Step 2: Verify PostgREST tables & GRANT permissions
                try {
                    tempService.pingDisorders()
                    showAlert("Connected to Supabase Auth & database!", isError = false)
                    onSaved?.invoke()
                    binding.root.postDelayed({ if (isAdded) dismiss() }, 650L)
                } catch (err: Exception) {
                    val readable = ApiClient.readableError(err)
                    onSaved?.invoke()
                    showAlert("Auth connected & saved, but DB check failed: $readable", isError = true)
                } finally {
                    resetButton()
                }
            }
        }

        return AlertDialog.Builder(requireContext())
            .setView(binding.root)
            .setNegativeButton("Close", null)
            .create()
    }

    private fun resetButton() {
        _binding?.let {
            it.btnTestAndSave.isEnabled = true
            it.btnTestAndSave.text = "Test & save connection"
        }
    }

    private fun showAlert(message: String, isError: Boolean) {
        binding.tvConfigAlert.text = message
        binding.tvConfigAlert.setBackgroundResource(
            if (isError) R.drawable.bg_alert_error else R.drawable.bg_alert_success
        )
        binding.tvConfigAlert.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (isError) R.color.helix_coral_dark else R.color.helix_healthy_ink
            )
        )
        binding.tvConfigAlert.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
