package com.helix.genomics.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.helix.genomics.HelixApp
import com.helix.genomics.data.api.ApiClient
import com.helix.genomics.data.api.SignUpRequest
import com.helix.genomics.data.api.toUserDto
import com.helix.genomics.databinding.FragmentRegisterBinding
import kotlinx.coroutines.launch

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.tvGoLogin.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        binding.btnRegister.setOnClickListener {
            attemptRegister()
        }
    }

    private fun attemptRegister() {
        val session = (requireActivity().application as HelixApp).sessionManager
        if (!session.hasSupabaseKey()) {
            showError("Configure your Supabase anon/publishable key first.")
            SupabaseConfigDialog {
                (activity as? AuthActivity)?.updateSupabaseBadge()
            }.show(parentFragmentManager, "supabase_config")
            return
        }

        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val org = binding.etOrg.text?.toString()?.trim().orEmpty().ifBlank { "Genomics lab" }
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirm = binding.etConfirm.text?.toString().orEmpty()

        if (fullName.length < 2) {
            showError("Please enter your full name.")
            return
        }
        if (email.isEmpty()) {
            showError("Please enter your email address.")
            return
        }
        if (password.length < 8 || !password.any(Char::isLetter) || !password.any(Char::isDigit)) {
            showError("Password must be 8+ characters with at least one letter and one number.")
            return
        }
        if (password != confirm) {
            showError("Passwords do not match.")
            return
        }

        binding.btnRegister.isEnabled = false
        binding.btnRegister.text = "Creating account…"
        binding.tvAlert.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.service.signUp(
                    SignUpRequest(
                        email = email,
                        password = password,
                        data = mapOf(
                            "full_name" to fullName,
                            "organization" to org,
                            "role" to "Researcher"
                        )
                    )
                )
                val accessToken = res.accessToken
                val authUser = res.user
                if (!accessToken.isNullOrBlank() && authUser != null) {
                    session.saveSession(accessToken, res.refreshToken, authUser.toUserDto())
                    (activity as? AuthActivity)?.onAuthenticated()
                } else {
                    parentFragmentManager.popBackStack()
                    (activity as? AuthActivity)?.showLogin(
                        prefillEmail = email,
                        successBanner = "Account created in Supabase! Check your email to confirm before signing in."
                    )
                }
            } catch (err: Exception) {
                showError(ApiClient.readableError(err))
            } finally {
                _binding?.let {
                    it.btnRegister.isEnabled = true
                    it.btnRegister.text = "Create account"
                }
            }
        }
    }

    private fun showError(message: String) {
        binding.tvAlert.text = message
        binding.tvAlert.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
