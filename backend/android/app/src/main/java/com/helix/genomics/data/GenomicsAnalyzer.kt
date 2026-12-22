package com.helix.genomics.data

import com.helix.genomics.data.api.AnalysisInsertDto
import com.helix.genomics.data.api.DisorderDto

/** Local motif scanner matching the Supabase public.disorders reference library. */
object GenomicsAnalyzer {

    fun cleanSequence(raw: String): String =
        raw.replace(Regex(">.*$", RegexOption.MULTILINE), "")
            .replace(Regex("[^ATCGatcg]"), "")
            .uppercase()

    fun analyze(
        userId: String,
        rawSequence: String,
        disorders: List<DisorderDto>,
        targetCondition: String = "auto"
    ): AnalysisInsertDto {
        val cleaned = cleanSequence(rawSequence)
        val matched = (if (targetCondition != "auto") {
            disorders.firstOrNull { it.id == targetCondition && cleaned.contains(it.pattern) }
        } else null) ?: disorders.firstOrNull { cleaned.contains(it.pattern) }

        return if (matched != null) {
            val start = cleaned.indexOf(matched.pattern)
            AnalysisInsertDto(
                userId = userId,
                disorderId = matched.id,
                disorderName = matched.name,
                gene = matched.gene,
                locus = matched.locus,
                variantClass = matched.label,
                pattern = matched.pattern,
                mutation = matched.mutation,
                precision = matched.precision,
                stability = matched.stability,
                risk = matched.risk,
                status = matched.status,
                isVariant = matched.id != "healthy",
                isMatch = true,
                matchStart = start,
                matchEnd = start + matched.pattern.length,
                targetCondition = targetCondition.ifBlank { "auto" },
                sequence = cleaned,
                baseCount = cleaned.length,
                accent = matched.accent,
                tint = matched.tint
            )
        } else {
            AnalysisInsertDto(
                userId = userId,
                disorderId = "unknown",
                disorderName = "No reference match",
                gene = "Unknown",
                locus = "Unknown",
                variantClass = "Unknown",
                pattern = "",
                mutation = "No pathogenic pattern identified",
                precision = "—",
                stability = "—",
                risk = "Unknown",
                status = "No match",
                isVariant = false,
                isMatch = false,
                matchStart = -1,
                matchEnd = -1,
                targetCondition = targetCondition.ifBlank { "auto" },
                sequence = cleaned,
                baseCount = cleaned.length,
                accent = "#728095",
                tint = "#edf1f3"
            )
        }
    }
}
