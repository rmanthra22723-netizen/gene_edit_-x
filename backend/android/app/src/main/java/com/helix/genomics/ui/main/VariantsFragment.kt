package com.helix.genomics.ui.main

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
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
import com.helix.genomics.data.api.DisorderDto
import com.helix.genomics.databinding.FragmentVariantsBinding
import kotlinx.coroutines.launch

class VariantsFragment : Fragment() {

    private var _binding: FragmentVariantsBinding? = null
    private val binding get() = _binding!!
    private var allDisorders: List<DisorderDto> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVariantsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                renderVariants(s?.toString().orEmpty())
            }
        })

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                allDisorders = ApiClient.service.getDisorders()
                (activity as? MainActivity)?.cachedDisorders = allDisorders
                renderVariants(binding.etSearch.text?.toString().orEmpty())
            } catch (err: Exception) {
                Toast.makeText(context, ApiClient.readableError(err), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun renderVariants(filter: String) {
        val query = filter.trim().lowercase()
        val items = if (query.isEmpty()) {
            allDisorders
        } else {
            allDisorders.filter {
                "${it.name} ${it.gene} ${it.locus} ${it.label}".lowercase().contains(query)
            }
        }

        val container = binding.variantsContainer
        container.removeAllViews()
        val ctx = requireContext()

        items.forEach { item ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.bg_card_white)
                setPadding(dp(14), dp(14), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
                setOnClickListener {
                    (activity as? MainActivity)?.openAnalysisWith(item.id, item.exampleSequence)
                }
            }

            val icon = TextView(ctx).apply {
                text = item.iconLetter
                gravity = Gravity.CENTER
                textSize = 15f
                typeface = Typeface.SERIF
                setTextColor(runCatching { Color.parseColor(item.accent) }.getOrDefault(Color.DKGRAY))
                background = GradientDrawable().apply {
                    cornerRadius = dp(9).toFloat()
                    setColor(runCatching { Color.parseColor(item.tint) }.getOrDefault(Color.LTGRAY))
                }
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
            }

            val copy = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(12)
                }
            }
            copy.addView(TextView(ctx).apply {
                text = item.name
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_ink))
            })
            copy.addView(TextView(ctx).apply {
                text = "${item.gene} · ${item.locus} · ${item.label}"
                textSize = 11f
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_muted))
            })
            copy.addView(TextView(ctx).apply {
                text = item.pattern
                textSize = 10f
                typeface = Typeface.MONOSPACE
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_teal))
            })

            card.addView(icon)
            card.addView(copy)
            card.addView(TextView(ctx).apply {
                text = "Analyze →"
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_navy))
            })
            container.addView(card)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
