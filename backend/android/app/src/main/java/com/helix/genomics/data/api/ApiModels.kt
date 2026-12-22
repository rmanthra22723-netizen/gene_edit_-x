package com.helix.genomics.data.api

import com.google.gson.annotations.SerializedName

/** App-level user profile merged from Supabase Auth user + public.profiles. */
data class UserDto(
    val id: String,
    @SerializedName("full_name") val fullName: String,
    val email: String,
    val organization: String = "Genomics lab",
    val role: String = "Researcher",
    val initials: String = "HX",
    @SerializedName("created_at") val createdAt: String? = null
)

// ---------------- Supabase Auth DTOs ----------------

data class SupabaseAuthUserDto(
    val id: String,
    val email: String? = null,
    @SerializedName("user_metadata") val userMetadata: Map<String, Any>? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class SupabaseTokenResponse(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("expires_in") val expiresIn: Long? = null,
    val user: SupabaseAuthUserDto? = null
)

data class SupabaseSignUpResponse(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    val user: SupabaseAuthUserDto? = null,
    val id: String? = null,
    val email: String? = null
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class RefreshRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class SignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>
)

data class RecoverPasswordRequest(
    val email: String
)

data class UpdateAuthPasswordRequest(
    val password: String
)

// ---------------- Supabase PostgREST Table DTOs ----------------

data class ProfileDto(
    val id: String,
    val email: String,
    @SerializedName("full_name") val fullName: String,
    val organization: String,
    val role: String,
    @SerializedName("created_at") val createdAt: String? = null
)

data class DisorderDto(
    val id: String,
    val name: String,
    val gene: String,
    val locus: String,
    val pattern: String,
    @SerializedName("example_sequence") val exampleSequence: String,
    val accent: String,
    val tint: String,
    val label: String,
    @SerializedName("icon_letter") val iconLetter: String,
    val mutation: String,
    val precision: String,
    val stability: String,
    val risk: String,
    val status: String,
    val summary: String,
    @SerializedName("sort_order") val sortOrder: Int = 0
)

data class ResearchNoteDto(
    val id: Int = 0,
    @SerializedName("index_label") val indexLabel: String,
    val title: String,
    val body: String
)

data class AnalysisDto(
    val id: Long,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("disorder_id") val disorderId: String,
    @SerializedName("disorder_name") val disorderName: String,
    val gene: String,
    val locus: String,
    @SerializedName("variant_class") val variantClass: String,
    val pattern: String = "",
    val mutation: String,
    val precision: String,
    val stability: String,
    val risk: String,
    val status: String,
    @SerializedName("is_variant") val isVariant: Boolean,
    @SerializedName("is_match") val isMatch: Boolean,
    @SerializedName("match_start") val matchStart: Int,
    @SerializedName("match_end") val matchEnd: Int,
    @SerializedName("target_condition") val targetCondition: String,
    val sequence: String,
    @SerializedName("base_count") val baseCount: Int,
    val accent: String,
    val tint: String,
    @SerializedName("created_at") val createdAt: String? = null
)

data class AnalysisInsertDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("disorder_id") val disorderId: String,
    @SerializedName("disorder_name") val disorderName: String,
    val gene: String,
    val locus: String,
    @SerializedName("variant_class") val variantClass: String,
    val pattern: String,
    val mutation: String,
    val precision: String,
    val stability: String,
    val risk: String,
    val status: String,
    @SerializedName("is_variant") val isVariant: Boolean,
    @SerializedName("is_match") val isMatch: Boolean,
    @SerializedName("match_start") val matchStart: Int,
    @SerializedName("match_end") val matchEnd: Int,
    @SerializedName("target_condition") val targetCondition: String,
    val sequence: String,
    @SerializedName("base_count") val baseCount: Int,
    val accent: String,
    val tint: String
)

fun SupabaseAuthUserDto.toUserDto(profile: ProfileDto? = null): UserDto {
    val metaName = (userMetadata?.get("full_name") as? String)?.trim()
    val metaOrg = (userMetadata?.get("organization") as? String)?.trim()
    val metaRole = (userMetadata?.get("role") as? String)?.trim()
    val mail = profile?.email?.ifBlank { email.orEmpty() } ?: email.orEmpty()
    val name = profile?.fullName?.ifBlank { null }
        ?: metaName?.ifBlank { null }
        ?: mail.substringBefore("@").ifBlank { "Helix User" }
    val org = profile?.organization?.ifBlank { null } ?: metaOrg?.ifBlank { null } ?: "Genomics lab"
    val role = profile?.role?.ifBlank { null } ?: metaRole?.ifBlank { null } ?: "Researcher"

    val parts = name.split(Regex("\\s+")).filter { it.isNotBlank() }
    val initials = when {
        parts.size >= 2 -> "${parts.first().first()}${parts.last().first()}".uppercase()
        parts.isNotEmpty() -> parts.first().take(2).uppercase()
        else -> "HX"
    }
    return UserDto(
        id = id,
        fullName = name,
        email = mail,
        organization = org,
        role = role,
        initials = initials,
        createdAt = profile?.createdAt ?: createdAt
    )
}
