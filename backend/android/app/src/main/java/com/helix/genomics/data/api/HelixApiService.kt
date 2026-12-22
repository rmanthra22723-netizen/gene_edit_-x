package com.helix.genomics.data.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

/** Direct Retrofit interface for Supabase Auth (/auth/v1) and PostgREST (/rest/v1). */
interface HelixApiService {

    // ---- Supabase Auth ----

    @GET("auth/v1/settings")
    suspend fun getAuthSettings(): Response<Unit>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signIn(@Body request: LoginRequest): SupabaseTokenResponse

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshToken(@Body request: RefreshRequest): SupabaseTokenResponse

    @POST("auth/v1/signup")
    suspend fun signUp(@Body request: SignUpRequest): SupabaseSignUpResponse

    @POST("auth/v1/recover")
    suspend fun recoverPassword(@Body request: RecoverPasswordRequest): Response<Unit>

    @GET("auth/v1/user")
    suspend fun getAuthUser(): SupabaseAuthUserDto

    @PUT("auth/v1/user")
    suspend fun updateAuthPassword(@Body request: UpdateAuthPasswordRequest): SupabaseAuthUserDto

    @POST("auth/v1/logout")
    suspend fun logout(): Response<Unit>

    // ---- Supabase PostgREST ----

    @GET("rest/v1/disorders?select=id&limit=1")
    suspend fun pingDisorders(): List<Map<String, String>>

    @GET("rest/v1/disorders?select=*&order=sort_order.asc")
    suspend fun getDisorders(): List<DisorderDto>

    @GET("rest/v1/research_notes?select=*&order=id.asc")
    suspend fun getResearchNotes(): List<ResearchNoteDto>

    @GET("rest/v1/profiles?select=*")
    suspend fun getProfile(@Query("id") idFilter: String): List<ProfileDto>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/profiles")
    suspend fun upsertProfile(@Body profile: ProfileDto): List<ProfileDto>

    @GET("rest/v1/analyses?select=*&order=created_at.desc,id.desc&limit=100")
    suspend fun getAnalyses(): List<AnalysisDto>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/analyses")
    suspend fun createAnalysis(@Body payload: AnalysisInsertDto): List<AnalysisDto>

    @DELETE("rest/v1/analyses")
    suspend fun deleteAnalysis(@Query("id") idFilter: String): Response<Unit>
}
