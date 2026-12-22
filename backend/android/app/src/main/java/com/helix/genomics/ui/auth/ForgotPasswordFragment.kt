package com.helix.genomics.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.helix.genomics.HelixApp
import com.helix.genomics.R
import com.helix.genomics.data.api.ApiClient
import com.helix.genomics.data.api.RecoverPasswordRequest
import com.helix.genomics.databinding.FragmentForgotPasswordBinding
import kotlinx.coroutines.launch

class ForgotPasswordFragment : Fragment() {

    private var _binding: FragmentForgotPasswordBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentForgotPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.tvTitle.text = "Reset via Supabase"
        binding.tvSubtitle.text = "Enter your email address and Supabase Auth will send a password recovery link."
        binding.tvHaveCode.visibility = View.GONE
        binding.btnSendCode.text = "Send recovery link"

        binding.btnSendCode.setOnClickListener { sendRecoveryEmail() }
        binding.tvBackLogin.setOnClickListener { parentFragmentManager.popBackStack() }
    }

    private fun sendRecoveryEmail() {
        val session = (requireActivity().application as HelixApp).sessionManager
        if (!session.hasSupabaseKey()) {
            showAlert("Configure your Supabase anon/publishable key first.", isError = true)
            SupabaseConfigDialog {
                (activity as? AuthActivity)?.updateSupabaseBadge()
            }.show(parentFragmentManager, "supabase_config")
            return
        }

        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        if (email.isEmpty()) {
            showAlert("Please enter your account email.", isError = true)
            return
        }

        binding.btnSendCode.isEnabled = false
        binding.btnSendCode.text = "Sending…"
        binding.tvAlert.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                ApiClient.service.recoverPassword(RecoverPasswordRequest(email))
                showAlert(
                    "If an account exists for $email, Supabase sent a password recovery link to your inbox.",
                    isError = false
                )
            } catch (err: Exception) {
                showAlert(ApiClient.readableError(err), isError = true)
            } finally {
                _binding?.let {
                    it.btnSendCode.isEnabled = true
                    it.btnSendCode.text = "Send recovery link"
                }
            }
        }
    }

    private fun showAlert(message: String, isError: Boolean) {
        binding.tvAlert.text = message
        binding.tvAlert.setBackgroundResource(
            if (isError) R.drawable.bg_alert_error else R.drawable.bg_alert_success
        )
        binding.tvAlert.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (isError) R.color.helix_coral_dark else R.color.helix_healthy_ink
            )
        )
        binding.tvAlert.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
