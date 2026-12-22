package com.helix.genomics.ui.main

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
import com.helix.genomics.data.api.ProfileDto
import com.helix.genomics.data.api.UserDto
import com.helix.genomics.databinding.DialogProfileBinding
import kotlinx.coroutines.launch

class ProfileDialogFragment : DialogFragment() {

    private var _binding: DialogProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogProfileBinding.inflate(layoutInflater)
        val session = (requireActivity().application as HelixApp).sessionManager
        val user = session.user

        binding.tvUserName.text = user?.fullName ?: "Helix User"
        binding.tvUserEmail.text = buildString {
            append(user?.email.orEmpty())
            append("\nBackend: Supabase (${session.supabaseHost()})")
        }
        binding.etFullName.setText(user?.fullName.orEmpty())
        binding.etOrg.setText(user?.organization ?: "Genomics lab")
        binding.etRole.setText(user?.role ?: "Researcher")

        binding.btnSaveProfile.setOnClickListener { saveProfile() }
        binding.btnLogoutModal.setOnClickListener {
            dismiss()
            (activity as? MainActivity)?.performLogout()
        }

        return AlertDialog.Builder(requireContext())
            .setView(binding.root)
            .setNegativeButton("Close", null)
            .create()
    }

    private fun saveProfile() {
        val session = (requireActivity().application as HelixApp).sessionManager
        val user = session.user ?: return
        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val org = binding.etOrg.text?.toString()?.trim().orEmpty().ifBlank { "Genomics lab" }
        val role = binding.etRole.text?.toString()?.trim().orEmpty().ifBlank { "Researcher" }

        binding.btnSaveProfile.isEnabled = false
        lifecycleScope.launch {
            try {
                val saved = ApiClient.service.upsertProfile(
                    ProfileDto(
                        id = user.id,
                        email = user.email,
                        fullName = fullName,
                        organization = org,
                        role = role
                    )
                ).firstOrNull()

                val updatedUser = UserDto(
                    id = user.id,
                    fullName = saved?.fullName ?: fullName,
                    email = user.email,
                    organization = saved?.organization ?: org,
                    role = saved?.role ?: role,
                    initials = computeInitials(saved?.fullName ?: fullName),
                    createdAt = saved?.createdAt ?: user.createdAt
                )
                session.user = updatedUser
                binding.tvUserName.text = updatedUser.fullName
                showAlert("Profile saved to Supabase.", isError = false)
            } catch (err: Exception) {
                showAlert(ApiClient.readableError(err), isError = true)
            } finally {
                _binding?.btnSaveProfile?.isEnabled = true
            }
        }
    }

    private fun computeInitials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts.first().first()}${parts.last().first()}".uppercase()
            parts.isNotEmpty() -> parts.first().take(2).uppercase()
            else -> "HX"
        }
    }

    private fun showAlert(message: String, isError: Boolean) {
        binding.tvProfileAlert.text = message
        binding.tvProfileAlert.setBackgroundResource(
            if (isError) R.drawable.bg_alert_error else R.drawable.bg_alert_success
        )
        binding.tvProfileAlert.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (isError) R.color.helix_coral_dark else R.color.helix_healthy_ink
            )
        )
        binding.tvProfileAlert.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
