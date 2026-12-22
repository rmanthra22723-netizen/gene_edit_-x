package com.helix.genomics.ui.main

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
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
import com.helix.genomics.data.api.AnalysisDto
import com.helix.genomics.data.api.ApiClient
import com.helix.genomics.data.api.DisorderDto
import com.helix.genomics.databinding.FragmentOverviewBinding
import kotlinx.coroutines.launch

class OverviewFragment : Fragment() {

    private var _binding: FragmentOverviewBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOverviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnStartAnalysis.setOnClickListener {
            (activity as? MainActivity)?.openAnalysisWith("auto", "")
        }
        binding.tvViewAllVariants.setOnClickListener {
            (activity as? MainActivity)?.openVariantsTab()
        }
        binding.swipeRefresh.setOnRefreshListener { loadOverview() }
        loadOverview()
    }

    private fun loadOverview() {
        binding.swipeRefresh.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val disorders = ApiClient.service.getDisorders()
                val analyses = ApiClient.service.getAnalyses()
                (activity as? MainActivity)?.cachedDisorders = disorders

                val variantsCount = analyses.count { it.isMatch && it.isVariant }
                val healthyCount = analyses.count { it.isMatch && it.disorderId == "healthy" }

                binding.signalRing.setCounts(analyses.size, variantsCount, healthyCount)
                binding.tvVariantCount.text = variantsCount.toString()
                binding.tvHealthyCount.text = healthyCount.toString()

                renderDisorderCards(disorders)
                renderRecentList(analyses.take(6))
            } catch (err: Exception) {
                Toast.makeText(context, ApiClient.readableError(err), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeRefresh?.isRefreshing = false
            }
        }
    }

    private fun renderDisorderCards(disorders: List<DisorderDto>) {
        val container = binding.disorderCardsContainer
        container.removeAllViews()
        val ctx = requireContext()

        disorders.forEach { item ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.bg_card_white)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
                setOnClickListener {
                    (activity as? MainActivity)?.openAnalysisWith(item.id, item.exampleSequence)
                }
            }

            val badge = TextView(ctx).apply {
                text = item.iconLetter
                gravity = Gravity.CENTER
                textSize = 15f
                typeface = Typeface.SERIF
                setTextColor(runCatching { Color.parseColor(item.accent) }.getOrDefault(Color.DKGRAY))
                background = GradientDrawable().apply {
                    cornerRadius = dp(9).toFloat()
                    setColor(runCatching { Color.parseColor(item.tint) }.getOrDefault(Color.LTGRAY))
                }
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            }

            val copy = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(12)
                }
            }
            copy.addView(TextView(ctx).apply {
                text = item.name
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_ink))
            })
            copy.addView(TextView(ctx).apply {
                text = "${item.gene} · ${item.locus} · ${item.label}"
                textSize = 11f
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_muted))
            })

            val arrow = TextView(ctx).apply {
                text = "→"
                textSize = 15f
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_muted))
            }

            card.addView(badge)
            card.addView(copy)
            card.addView(arrow)
            container.addView(card)
        }
    }

    private fun renderRecentList(analyses: List<AnalysisDto>) {
        val container = binding.recentListContainer
        container.removeAllViews()
        val ctx = requireContext()

        if (analyses.isEmpty()) {
            container.addView(TextView(ctx).apply {
                text = "No analyses yet. Run your first sequence to sync with Supabase."
                textSize = 12f
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_muted_light))
                setPadding(0, dp(8), 0, dp(4))
            })
            return
        }

        analyses.forEach { item ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(10), 0, dp(10))
                setOnClickListener {
                    (activity as? MainActivity)?.openAnalysisResult(item)
                }
            }

            val copy = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            copy.addView(TextView(ctx).apply {
                text = item.disorderName
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_ink))
            })
            copy.addView(TextView(ctx).apply {
                text = "${item.gene} · ${item.baseCount} bases"
                textSize = 11f
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_muted))
            })

            val pill = TextView(ctx).apply {
                text = item.status
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setBackgroundResource(
                    if (item.isVariant) R.drawable.bg_status_pill_variant else R.drawable.bg_status_pill
                )
                setTextColor(
                    ContextCompat.getColor(
                        ctx,
                        if (item.isVariant) R.color.helix_variant_ink else R.color.helix_healthy_ink
                    )
                )
            }

            val deleteBtn = TextView(ctx).apply {
                text = "×"
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(ctx, R.color.helix_muted))
                layoutParams = LinearLayout.LayoutParams(dp(32), dp(32)).apply {
                    marginStart = dp(6)
                }
                setOnClickListener { deleteAnalysis(item) }
            }

            row.addView(copy)
            row.addView(pill)
            row.addView(deleteBtn)
            container.addView(row)

            val divider = View(ctx).apply {
                setBackgroundColor(ContextCompat.getColor(ctx, R.color.helix_line))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1)
            }
            container.addView(divider)
        }
    }

    private fun deleteAnalysis(item: AnalysisDto) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.service.deleteAnalysis("eq.${item.id}")
                if (res.isSuccessful) {
                    Toast.makeText(context, "Analysis deleted from Supabase.", Toast.LENGTH_SHORT).show()
                    loadOverview()
                } else {
                    Toast.makeText(context, "Delete failed (${res.code()}).", Toast.LENGTH_SHORT).show()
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
