package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class OtpVerifyResult(
    val customToken: String,
    val isNewUser: Boolean
)

class BrevoOtpAuthService(
    private val baseUrl: String = DEFAULT_OTP_SERVER_URL
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun sendOtp(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = email.trim().lowercase()
            val payload = JSONObject().apply {
                put("email", cleanEmail)
            }.toString()

            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/auth/send-otp")
                .post(payload.toRequestBody(jsonMediaType))
                .addHeader("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val serverError = extractErrorMessage(rawBody, response.code)
                    return@withContext Result.failure(IllegalStateException(serverError))
                }
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyOtp(email: String, otp: String): Result<OtpVerifyResult> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = email.trim().lowercase()
            val cleanOtp = otp.trim()
            val payload = JSONObject().apply {
                put("email", cleanEmail)
                put("otp", cleanOtp)
            }.toString()

            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/auth/verify-otp")
                .post(payload.toRequestBody(jsonMediaType))
                .addHeader("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val serverError = extractErrorMessage(rawBody, response.code)
                    return@withContext Result.failure(IllegalStateException(serverError))
                }
                val json = JSONObject(rawBody)
                val customToken = json.optString("customToken", "").trim()
                if (customToken.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException("Missing authentication token from server.")
                    )
                }
                val isNewUser = json.optBoolean("isNewUser", false)
                Result.success(OtpVerifyResult(customToken = customToken, isNewUser = isNewUser))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractErrorMessage(rawBody: String, statusCode: Int): String {
        return try {
            val json = JSONObject(rawBody)
            val err = json.optString("error", "").trim()
            if (err.isNotEmpty()) err else "Server returned HTTP $statusCode"
        } catch (_: Exception) {
            if (rawBody.isNotBlank() && rawBody.length < 180) rawBody else "Server returned HTTP $statusCode"
        }
    }

    companion object {
        const val DEFAULT_OTP_SERVER_URL = "https://novalearn-otp-server.onrender.com"
    }
}
