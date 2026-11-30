package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import org.json.JSONArray
import org.json.JSONObject

// --- Request DTOs matching FastAPI Pydantic schemas (extra="forbid") ---

@JsonClass(generateAdapter = false)
data class RegisterRequest(
    @Json(name = "full_name") val fullName: String,
    @Json(name = "email") val email: String,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = false)
data class ResendVerificationRequest(
    @Json(name = "email") val email: String
)

@JsonClass(generateAdapter = false)
data class VerifyEmailRequest(
    @Json(name = "email") val email: String,
    @Json(name = "code") val code: String
)

@JsonClass(generateAdapter = false)
data class PasswordResetRequestDto(
    @Json(name = "email") val email: String
)

@JsonClass(generateAdapter = false)
data class PasswordResetConfirmDto(
    @Json(name = "email") val email: String,
    @Json(name = "code") val code: String,
    @Json(name = "new_password") val newPassword: String
)

@JsonClass(generateAdapter = false)
data class LoginRequest(
    @Json(name = "email") val email: String,
    @Json(name = "password") val password: String
)

// --- Response DTOs matching FastAPI endpoints ---

@JsonClass(generateAdapter = false)
data class AuthStatusResponse(
    @Json(name = "message") val message: String = "",
    @Json(name = "status") val status: String = ""
)

@JsonClass(generateAdapter = false)
data class LoginResponse(
    @Json(name = "message") val message: String = "",
    @Json(name = "csrf_token") val csrfToken: String = "",
    @Json(name = "expires_at") val expiresAt: String = ""
)

@JsonClass(generateAdapter = false)
data class SessionUserDto(
    @Json(name = "id") val id: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "email") val email: String,
    @Json(name = "status") val status: String,
    @Json(name = "email_verified") val emailVerified: Boolean,
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "roles") val roles: List<String> = emptyList()
)

@JsonClass(generateAdapter = false)
data class SessionBootstrapResponse(
    @Json(name = "csrf_token") val csrfToken: String,
    @Json(name = "expires_at") val expiresAt: String,
    @Json(name = "user") val user: SessionUserDto
)

@JsonClass(generateAdapter = false)
data class LogoutResponse(
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = false)
data class SessionItemDto(
    @Json(name = "id") val id: String,
    @Json(name = "device_category") val deviceCategory: String? = null,
    @Json(name = "operating_system") val operatingSystem: String? = null,
    @Json(name = "browser") val browser: String? = null,
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "last_activity_at") val lastActivityAt: String = "",
    @Json(name = "expires_at") val expiresAt: String = "",
    @Json(name = "is_current") val isCurrent: Boolean = false,
    @Json(name = "status") val status: String = ""
)

@JsonClass(generateAdapter = false)
data class SessionListResponse(
    @Json(name = "sessions") val sessions: List<SessionItemDto> = emptyList()
)

@JsonClass(generateAdapter = false)
data class RevokeOthersResponse(
    @Json(name = "revoked") val revoked: Int = 0
)

@JsonClass(generateAdapter = false)
data class SecurityEventDto(
    @Json(name = "event_type") val eventType: String = "",
    @Json(name = "action") val action: String = "",
    @Json(name = "outcome") val outcome: String = "",
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = false)
data class SecurityActivityResponse(
    @Json(name = "events") val events: List<SecurityEventDto> = emptyList()
)

object FastApiErrorParser {
    fun extractDetail(rawBody: String?): String? {
        if (rawBody.isNullOrBlank()) return null
        return runCatching {
            val json = JSONObject(rawBody)
            when (val detail = json.opt("detail")) {
                is String -> detail.takeIf { it.isNotBlank() }
                is JSONArray -> {
                    val first = detail.optJSONObject(0)
                    first?.optString("msg")?.takeIf { it.isNotBlank() }
                        ?: first?.toString()
                }
                else -> json.optString("message").takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }
}
