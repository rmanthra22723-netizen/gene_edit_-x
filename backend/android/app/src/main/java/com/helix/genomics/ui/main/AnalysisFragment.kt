package com.helix.genomics.ui.main

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.helix.genomics.HelixApp
import com.helix.genomics.R
import com.helix.genomics.data.GenomicsAnalyzer
import com.helix.genomics.data.api.AnalysisDto
import com.helix.genomics.data.api.ApiClient
import com.helix.genomics.data.api.DisorderDto
import com.helix.genomics.databinding.FragmentAnalysisBinding
import kotlinx.coroutines.launch

class AnalysisFragment : Fragment() {

    private var _binding: FragmentAnalysisBinding? = null
    private val binding get() = _binding!!
    private var disorders: List<DisorderDto> = emptyList()
    private val conditionIds = mutableListOf("auto")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnalysisBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.etSequence.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val count = GenomicsAnalyzer.cleanSequence(s?.toString().orEmpty()).length
                binding.tvBaseCount.text = "$count bases"
            }
        })

        binding.btnClear.setOnClickListener {
            binding.etSequence.setText("")
            binding.spinnerCondition.setSelection(0)
            binding.tvAnalysisError.visibility = View.GONE
            binding.resultCard.visibility = View.GONE
        }

        binding.btnAnalyze.setOnClickListener { runAnalysis() }

        val main = activity as? MainActivity
        disorders = main?.cachedDisorders.orEmpty()
        setupConditionsAndChips()

        if (disorders.isEmpty()) {
            viewLifecycleOwner.lifecycleScope.launch {
                runCatching { ApiClient.service.getDisorders() }
                    .onSuccess { list ->
                        disorders = list
                        main?.cachedDisorders = list
                        if (_binding != null) setupConditionsAndChips()
                    }
            }
        }

        main?.let {
            val seq = it.pendingSequence
            val cond = it.pendingConditionId
            val existing = it.pendingAnalysis
            if (!seq.isNullOrBlank()) {
                binding.etSequence.setText(seq)
            }
            if (!cond.isNullOrBlank()) {
                val idx = conditionIds.indexOf(cond)
                if (idx >= 0) binding.spinnerCondition.setSelection(idx)
            }
            if (existing != null) {
                renderResult(existing)
            }
            it.pendingSequence = null
            it.pendingConditionId = null
            it.pendingAnalysis = null
        }
    }

    private fun setupConditionsAndChips() {
        val labels = mutableListOf("Auto detect")
        conditionIds.clear()
        conditionIds.add("auto")
        disorders.forEach { d ->
            labels.add(d.name)
            conditionIds.add(d.id)
        }
        binding.spinnerCondition.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            labels
        )

        val row = binding.exampleChipsRow
        row.removeAllViews()
        disorders.forEach { d ->
            val chip = TextView(requireContext()).apply {
                text = d.name.replace(" variant", "")
                textSize = 11f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.helix_ink))
                setBackgroundResource(R.drawable.bg_demo_chip)
                setPadding(dp(12), dp(6), dp(12), dp(6))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
                setOnClickListener {
                    binding.etSequence.setText(d.exampleSequence)
                    val idx = conditionIds.indexOf(d.id)
                    if (idx >= 0) binding.spinnerCondition.setSelection(idx)
                }
            }
            row.addView(chip)
        }
    }

    private fun runAnalysis() {
        val cleaned = GenomicsAnalyzer.cleanSequence(binding.etSequence.text?.toString().orEmpty())
        if (cleaned.length < 20) {
            binding.tvAnalysisError.text = "Please enter at least 20 valid DNA bases (A, T, C, G)."
            binding.tvAnalysisError.visibility = View.VISIBLE
            return
        }

        val session = (requireActivity().application as HelixApp).sessionManager
        val userId = session.user?.id ?: run {
            binding.tvAnalysisError.text = "Please sign in again."
            binding.tvAnalysisError.visibility = View.VISIBLE
            return
        }

        val selectedPos = binding.spinnerCondition.selectedItemPosition
        val targetCondition = conditionIds.getOrElse(selectedPos) { "auto" }

        binding.tvAnalysisError.visibility = View.GONE
        binding.btnAnalyze.isEnabled = false
        binding.progressAnalyze.visibility = View.VISIBLE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                if (disorders.isEmpty()) {
                    disorders = ApiClient.service.getDisorders()
                    (activity as? MainActivity)?.cachedDisorders = disorders
                }
                val payload = GenomicsAnalyzer.analyze(userId, cleaned, disorders, targetCondition)
                val saved = ApiClient.service.createAnalysis(payload).firstOrNull()
                    ?: error("Supabase did not return the saved analysis.")
                renderResult(saved)
                Toast.makeText(context, "Analysis saved to Supabase!", Toast.LENGTH_SHORT).show()
            } catch (err: Exception) {
                binding.tvAnalysisError.text = ApiClient.readableError(err)
                binding.tvAnalysisError.visibility = View.VISIBLE
            } finally {
                _binding?.let {
                    it.btnAnalyze.isEnabled = true
                    it.progressAnalyze.visibility = View.GONE
                }
            }
        }
    }

    private fun renderResult(analysis: AnalysisDto) {
        binding.resultCard.visibility = View.VISIBLE
        binding.tvResultKicker.text = "ANALYSIS RESULT · SUPABASE #${analysis.id}"
        binding.tvResultName.text = analysis.disorderName
        binding.tvResultStatus.text = analysis.status
        binding.tvResultStatus.setBackgroundResource(
            if (analysis.isVariant) R.drawable.bg_status_pill_variant else R.drawable.bg_status_pill
        )
        binding.tvResultStatus.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (analysis.isVariant) R.color.helix_variant_ink else R.color.helix_healthy_ink
            )
        )

        binding.tvFactsSummary.text = buildString {
            append("Gene locus: ${analysis.gene} · ${analysis.locus}\n")
            append("Mutation: ${analysis.mutation}\n")
            append("Precision: ${analysis.precision}  |  Stability: ${analysis.stability}\n")
            append("Off-target risk: ${analysis.risk}  |  Bases: ${analysis.baseCount}")
        }

        val seq = analysis.sequence.take(260)
        val spannable = SpannableStringBuilder(seq)
        if (analysis.isMatch && analysis.matchStart >= 0 && analysis.matchEnd > analysis.matchStart) {
            val start = analysis.matchStart.coerceAtMost(seq.length)
            val end = analysis.matchEnd.coerceAtMost(seq.length)
            val bg = if (analysis.disorderId == "healthy") "#BEDED5" else "#E9A29A"
            val fg = if (analysis.disorderId == "healthy") "#356A60" else "#7A302A"
            spannable.setSpan(BackgroundColorSpan(Color.parseColor(bg)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            spannable.setSpan(ForegroundColorSpan(Color.parseColor(fg)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            spannable.setSpan(StyleSpan(android.graphics.Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        binding.tvHighlightedSequence.text = spannable
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
