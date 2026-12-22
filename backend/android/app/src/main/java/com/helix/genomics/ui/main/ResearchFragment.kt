package com.helix.genomics.ui.main

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.helix.genomics.R
import com.helix.genomics.data.api.ApiClient
import com.helix.genomics.databinding.FragmentResearchBinding
import kotlinx.coroutines.launch

class ResearchFragment : Fragment() {

    private var _binding: FragmentResearchBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val notes = ApiClient.service.getResearchNotes()
                binding.tvResearchHeadline.text = "Precision editing,\nmeasured responsibly."
                binding.tvResearchSubtitle.text = "Review emerging genomic therapies and the evidence questions that remain."

                val container = binding.researchNotesContainer
                container.removeAllViews()
                val ctx = requireContext()

                notes.forEach { note ->
                    val card = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        setBackgroundResource(R.drawable.bg_card_white)
                        setPadding(dp(18), dp(18), dp(18), dp(18))
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = dp(12) }
                    }
                    card.addView(TextView(ctx).apply {
                        text = note.indexLabel
                        textSize = 11f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(ContextCompat.getColor(ctx, R.color.helix_teal))
                    })
                    card.addView(TextView(ctx).apply {
                        text = note.title
                        textSize = 17f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(ContextCompat.getColor(ctx, R.color.helix_ink))
                        setPadding(0, dp(6), 0, dp(4))
                    })
                    card.addView(TextView(ctx).apply {
                        text = note.body
                        textSize = 13f
                        setTextColor(ContextCompat.getColor(ctx, R.color.helix_muted))
                    })
                    container.addView(card)
                }
            } catch (err: Exception) {
                Toast.makeText(context, ApiClient.readableError(err), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
