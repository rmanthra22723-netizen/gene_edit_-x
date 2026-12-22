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
import com.helix.genomics.data.api.LoginRequest
import com.helix.genomics.data.api.toUserDto
import com.helix.genomics.databinding.FragmentLoginBinding
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val session = (requireActivity().application as HelixApp).sessionManager
        updateBackendNotice(session.supabaseHost(), session.hasSupabaseKey())
        if (session.hasSupabaseKey()) {
            verifyLiveSupabaseStatus(session.supabaseHost())
        }

        arguments?.getString(ARG_EMAIL)?.let { binding.etEmail.setText(it) }
        arguments?.getString(ARG_BANNER)?.let { showAlert(it, isError = false) }

        binding.btnDemoFill.setOnClickListener {
            SupabaseConfigDialog {
                updateBackendNotice(session.supabaseHost(), session.hasSupabaseKey())
                if (session.hasSupabaseKey()) verifyLiveSupabaseStatus(session.supabaseHost())
                (activity as? AuthActivity)?.updateSupabaseBadge()
            }.show(parentFragmentManager, "supabase_config")
        }

        binding.tvGoRegister.setOnClickListener {
            (activity as? AuthActivity)?.showRegister()
        }

        binding.tvForgotPassword.setOnClickListener {
            (activity as? AuthActivity)?.showForgotPassword()
        }

        binding.btnLogin.setOnClickListener {
            attemptLogin()
        }
    }

    private fun updateBackendNotice(host: String, hasKey: Boolean) {
        binding.btnDemoFill.text = if (hasKey) {
            "Checking Supabase · $host"
        } else {
            "Tap to configure Supabase anon key ($host)"
        }
    }

    private fun verifyLiveSupabaseStatus(host: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val statusText = try {
                val authRes = ApiClient.service.getAuthSettings()
                if (!authRes.isSuccessful) {
                    "Supabase Auth error (${authRes.code()}) · tap to configure"
                } else {
                    ApiClient.service.pingDisorders()
                    "Supabase connected · $host"
                }
            } catch (err: Exception) {
                val msg = ApiClient.readableError(err)
                when {
                    msg.contains("Permission denied", ignoreCase = true) ->
                        "Run GRANT SQL in Supabase · tap for details"
                    msg.contains("not created yet", ignoreCase = true) ->
                        "Run supabase/schema.sql · tap for details"
                    else -> "Supabase offline · tap to configure"
                }
            }
            _binding?.btnDemoFill?.text = statusText
        }
    }

    private fun attemptLogin() {
        val session = (requireActivity().application as HelixApp).sessionManager
        if (!session.hasSupabaseKey()) {
            showAlert("Configure your Supabase anon/publishable key first.", isError = true)
            SupabaseConfigDialog {
                updateBackendNotice(session.supabaseHost(), session.hasSupabaseKey())
                (activity as? AuthActivity)?.updateSupabaseBadge()
                binding.tvAlert.visibility = View.GONE
            }.show(parentFragmentManager, "supabase_config")
            return
        }

        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        if (email.isEmpty() || password.isEmpty()) {
            showAlert("Please enter both email and password.", isError = true)
            return
        }

        binding.btnLogin.isEnabled = false
        binding.btnLogin.text = "Signing in…"
        binding.tvAlert.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.service.signIn(LoginRequest(email, password))
                val accessToken = res.accessToken ?: error("Missing Supabase access token.")
                val authUser = res.user ?: error("Missing Supabase user object.")
                session.saveSession(accessToken, res.refreshToken, authUser.toUserDto())

                // Hydrate full profile row from public.profiles
                val profile = runCatching {
                    ApiClient.service.getProfile("eq.${authUser.id}").firstOrNull()
                }.getOrNull()
                if (profile != null) {
                    session.user = authUser.toUserDto(profile)
                }

                (activity as? AuthActivity)?.onAuthenticated()
            } catch (err: Exception) {
                showAlert(ApiClient.readableError(err), isError = true)
            } finally {
                _binding?.let {
                    it.btnLogin.isEnabled = true
                    it.btnLogin.text = "Sign in"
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

    companion object {
        private const val ARG_EMAIL = "email"
        private const val ARG_BANNER = "banner"

        fun newInstance(email: String?, banner: String?): LoginFragment =
            LoginFragment().apply {
                arguments = Bundle().apply {
                    if (!email.isNullOrBlank()) putString(ARG_EMAIL, email)
                    if (!banner.isNullOrBlank()) putString(ARG_BANNER, banner)
                }
            }
    }
}
