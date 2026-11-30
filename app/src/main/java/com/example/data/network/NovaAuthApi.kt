package com.example.data.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Retrofit contract strictly matching verified endpoints under /api/v1/auth in FastAPI backend.
 */
interface NovaAuthApi {

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<AuthStatusResponse>

    @POST("api/v1/auth/resend-verification")
    suspend fun resendVerification(@Body body: ResendVerificationRequest): Response<AuthStatusResponse>

    @POST("api/v1/auth/verify-email")
    suspend fun verifyEmail(@Body body: VerifyEmailRequest): Response<AuthStatusResponse>

    @POST("api/v1/auth/password-reset/request")
    suspend fun requestPasswordReset(@Body body: PasswordResetRequestDto): Response<AuthStatusResponse>

    @POST("api/v1/auth/password-reset/confirm")
    suspend fun confirmPasswordReset(@Body body: PasswordResetConfirmDto): Response<AuthStatusResponse>

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<LoginResponse>

    @POST("api/v1/auth/session/bootstrap")
    suspend fun bootstrapSession(): Response<SessionBootstrapResponse>

    @POST("api/v1/auth/logout")
    suspend fun logout(): Response<LogoutResponse>

    @GET("api/v1/auth/sessions")
    suspend fun getSessions(): Response<SessionListResponse>

    @DELETE("api/v1/auth/sessions/{sessionId}")
    suspend fun revokeSession(@Path("sessionId") sessionId: String): Response<Unit>

    @POST("api/v1/auth/sessions/revoke-others")
    suspend fun revokeOtherSessions(): Response<RevokeOthersResponse>

    @POST("api/v1/auth/sessions/revoke-all")
    suspend fun revokeAllSessions(): Response<Unit>

    @GET("api/v1/auth/security/activity")
    suspend fun getSecurityActivity(): Response<SecurityActivityResponse>
}
