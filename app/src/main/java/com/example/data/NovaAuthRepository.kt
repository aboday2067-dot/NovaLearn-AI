package com.example.data

import android.content.Context
import com.example.BuildConfig
import com.example.core.AuthInputValidator
import com.example.core.BackendSessionUser
import com.example.core.RememberedAccountHint
import com.example.core.SecureSessionManager
import com.example.core.StoredSessionData
import com.example.data.network.AuthStatusResponse
import com.example.data.network.FastApiErrorParser
import com.example.data.network.LoginRequest
import com.example.data.network.NovaAuthApi
import com.example.data.network.PasswordResetConfirmDto
import com.example.data.network.PasswordResetRequestDto
import com.example.data.network.PersistentSessionCookieJar
import com.example.data.network.RegisterRequest
import com.example.data.network.ResendVerificationRequest
import com.example.data.network.SecurityEventDto
import com.example.data.network.SessionItemDto
import com.example.data.network.SessionNetworkClient
import com.example.data.network.SessionUserDto
import com.example.data.network.VerifyEmailRequest
import com.example.model.NovaWorld
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException

sealed interface BackendSessionState {
    data object Restoring : BackendSessionState
    data object Unauthenticated : BackendSessionState
    data class Authenticated(
        val user: BackendSessionUser,
        val csrfToken: String,
        val expiresAt: String
    ) : BackendSessionState
}

class FastApiAuthException(
    val statusCode: Int,
    val detail: String?,
    val messageEn: String,
    val messageAr: String,
    val isMfaRequired: Boolean = false,
    val isRateLimited: Boolean = false,
    val isServiceUnavailable: Boolean = false,
    val isCsrfError: Boolean = false
) : Exception(messageEn) {
    fun localizedMessage(isArabic: Boolean): String = if (isArabic) messageAr else messageEn
}

/**
 * Single Source of Truth (SSOT) for NovaLearn authentication and session lifecycle.
 * Communicates strictly with verified FastAPI /api/v1/auth endpoints.
 */
class NovaAuthRepository internal constructor(
    private val sessionManager: SecureSessionManager,
    private val cookieJar: PersistentSessionCookieJar,
    private val api: NovaAuthApi
) {
    private val sessionMutex = Mutex()

    @Volatile
    private var cachedCsrfToken: String? = null

    private val _sessionStateFlow = MutableStateFlow<BackendSessionState>(BackendSessionState.Restoring)
    val sessionStateFlow: StateFlow<BackendSessionState> = _sessionStateFlow.asStateFlow()

    val rememberedAccountsFlow: Flow<List<RememberedAccountHint>> = sessionManager.rememberedAccountsFlow

    fun currentCsrfToken(): String? = cachedCsrfToken

    suspend fun getRememberedHints(): List<RememberedAccountHint> = sessionManager.getRememberedHints()

    suspend fun consumePendingStage(): NovaWorld? = sessionManager.consumePendingStage()

    suspend fun restoreSessionOnLaunch() {
        sessionMutex.withLock {
            val stored = sessionManager.readSession()
            if (stored != null) {
                cachedCsrfToken = stored.csrfToken
            }
            if (!cookieJar.hasActiveCookies()) {
                if (stored != null) {
                    sessionManager.clearSession()
                    cachedCsrfToken = null
                }
                _sessionStateFlow.value = BackendSessionState.Unauthenticated
                return
            }

            try {
                val resp = api.bootstrapSession()
                if (resp.isSuccessful) {
                    val body = resp.body()
                    if (body != null) {
                        val user = body.user.toDomain()
                        cachedCsrfToken = body.csrfToken
                        sessionManager.saveSession(
                            StoredSessionData(
                                csrfToken = body.csrfToken,
                                expiresAt = body.expiresAt,
                                user = user
                            )
                        )
                        _sessionStateFlow.value = BackendSessionState.Authenticated(
                            user = user,
                            csrfToken = body.csrfToken,
                            expiresAt = body.expiresAt
                        )
                        return
                    }
                }
                if (resp.code() == 401 || resp.code() == 403) {
                    clearAllSessionStateLocked()
                    return
                }
                if (stored != null) {
                    _sessionStateFlow.value = BackendSessionState.Authenticated(
                        user = stored.user,
                        csrfToken = stored.csrfToken,
                        expiresAt = stored.expiresAt
                    )
                } else {
                    clearAllSessionStateLocked()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                if (stored != null) {
                    _sessionStateFlow.value = BackendSessionState.Authenticated(
                        user = stored.user,
                        csrfToken = stored.csrfToken,
                        expiresAt = stored.expiresAt
                    )
                } else {
                    _sessionStateFlow.value = BackendSessionState.Unauthenticated
                }
            }
        }
    }

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        selectedStage: NovaWorld
    ): Result<AuthStatusResponse> {
        val cleanName = fullName.trim()
        val cleanEmail = AuthInputValidator.normalizeEmail(email)
        return executeApiCall {
            sessionManager.savePendingStage(selectedStage)
            val response = api.register(
                RegisterRequest(
                    fullName = cleanName,
                    email = cleanEmail,
                    password = password
                )
            )
            if (response.isSuccessful) {
                sessionManager.upsertRememberedHint(cleanEmail, cleanName, selectedStage)
            }
            response
        }
    }

    suspend fun resendVerification(email: String): Result<AuthStatusResponse> {
        val cleanEmail = AuthInputValidator.normalizeEmail(email)
        return executeApiCall {
            api.resendVerification(ResendVerificationRequest(email = cleanEmail))
        }
    }

    /**
     * Backend /verify-email validates the 6-digit OTP without creating a session cookie.
     * Immediately executes /login + /session/bootstrap so the user signs in smoothly.
     */
    suspend fun verifyEmailAndSignIn(
        email: String,
        code: String,
        password: String,
        fullNameFallback: String? = null
    ): Result<BackendSessionUser> {
        val cleanEmail = AuthInputValidator.normalizeEmail(email)
        val cleanCode = code.trim()
        val verifyRes = executeApiCall {
            api.verifyEmail(VerifyEmailRequest(email = cleanEmail, code = cleanCode))
        }
        if (verifyRes.isFailure) {
            return Result.failure(verifyRes.exceptionOrNull()!!)
        }
        return login(cleanEmail, password, fullNameFallback)
    }

    suspend fun login(
        email: String,
        password: String,
        fullNameHintFallback: String? = null
    ): Result<BackendSessionUser> = sessionMutex.withLock {
        val cleanEmail = AuthInputValidator.normalizeEmail(email)
        return try {
            val loginResp = api.login(LoginRequest(email = cleanEmail, password = password))
            if (!loginResp.isSuccessful) {
                return Result.failure(mapHttpError(loginResp, isLoginEndpoint = true))
            }
            val loginBody = loginResp.body()
            if (loginBody != null && loginBody.csrfToken.isNotBlank()) {
                cachedCsrfToken = loginBody.csrfToken
            }

            val bootstrapResp = api.bootstrapSession()
            if (!bootstrapResp.isSuccessful) {
                clearAllSessionStateLocked()
                return Result.failure(mapHttpError(bootstrapResp, isLoginEndpoint = false))
            }
            val bootstrapBody = bootstrapResp.body()
                ?: return Result.failure(
                    FastApiAuthException(
                        statusCode = 500,
                        detail = "Empty session bootstrap payload",
                        messageEn = "Unexpected empty response while loading your session.",
                        messageAr = "استجابة فارغة غير متوقعة أثناء تحميل جلستك."
                    )
                )

            val user = bootstrapBody.user.toDomain()
            cachedCsrfToken = bootstrapBody.csrfToken
            sessionManager.saveSession(
                StoredSessionData(
                    csrfToken = bootstrapBody.csrfToken,
                    expiresAt = bootstrapBody.expiresAt,
                    user = user
                )
            )
            val stageHint = sessionManager.peekPendingStage() ?: NovaWorld.SCHOOL
            sessionManager.upsertRememberedHint(
                email = user.email,
                displayName = user.fullName.ifBlank { fullNameHintFallback.orEmpty() },
                preferredStage = stageHint
            )
            _sessionStateFlow.value = BackendSessionState.Authenticated(
                user = user,
                csrfToken = bootstrapBody.csrfToken,
                expiresAt = bootstrapBody.expiresAt
            )
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(mapNetworkError(e))
        } catch (e: Exception) {
            Result.failure(mapUnexpectedError(e))
        }
    }

    suspend fun requestPasswordReset(email: String): Result<AuthStatusResponse> {
        val cleanEmail = AuthInputValidator.normalizeEmail(email)
        return executeApiCall {
            api.requestPasswordReset(PasswordResetRequestDto(email = cleanEmail))
        }
    }

    suspend fun confirmPasswordReset(
        email: String,
        code: String,
        newPassword: String
    ): Result<AuthStatusResponse> {
        val cleanEmail = AuthInputValidator.normalizeEmail(email)
        return executeApiCall {
            api.confirmPasswordReset(
                PasswordResetConfirmDto(
                    email = cleanEmail,
                    code = code.trim(),
                    newPassword = newPassword
                )
            )
        }
    }

    suspend fun bootstrapSession(): Result<BackendSessionUser> = sessionMutex.withLock {
        return try {
            val resp = api.bootstrapSession()
            if (!resp.isSuccessful) {
                if (resp.code() == 401 || resp.code() == 403) {
                    clearAllSessionStateLocked()
                }
                return Result.failure(mapHttpError(resp))
            }
            val body = resp.body()
                ?: return Result.failure(
                    FastApiAuthException(
                        statusCode = 500,
                        detail = "Empty bootstrap body",
                        messageEn = "Unable to refresh session state.",
                        messageAr = "تعذر تحديث حالة الجلسة."
                    )
                )
            val user = body.user.toDomain()
            cachedCsrfToken = body.csrfToken
            sessionManager.saveSession(
                StoredSessionData(
                    csrfToken = body.csrfToken,
                    expiresAt = body.expiresAt,
                    user = user
                )
            )
            _sessionStateFlow.value = BackendSessionState.Authenticated(
                user = user,
                csrfToken = body.csrfToken,
                expiresAt = body.expiresAt
            )
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(mapNetworkError(e))
        } catch (e: Exception) {
            Result.failure(mapUnexpectedError(e))
        }
    }

    suspend fun logout(): Result<Unit> = withContext(NonCancellable) {
        sessionMutex.withLock {
            try {
                val resp = api.logout()
                if (!resp.isSuccessful && resp.code() == 403) {
                    val detail = FastApiErrorParser.extractDetail(resp.errorBody()?.string())
                    if (detail?.contains("csrf", ignoreCase = true) == true) {
                        val refreshed = api.bootstrapSession()
                        if (refreshed.isSuccessful) {
                            cachedCsrfToken = refreshed.body()?.csrfToken
                            api.logout()
                        }
                    }
                }
            } catch (_: Exception) {
                // Always clear local session even if server is offline during logout.
            } finally {
                clearAllSessionStateLocked()
            }
            Result.success(Unit)
        }
    }

    suspend fun getSessions(): Result<List<SessionItemDto>> {
        return executeApiCall { api.getSessions() }.map { it.sessions }
    }

    suspend fun revokeSession(sessionId: String): Result<Unit> {
        return executeCsrfProtectedMutation { api.revokeSession(sessionId) }.map { }
    }

    suspend fun revokeOtherSessions(): Result<Int> {
        return executeCsrfProtectedMutation { api.revokeOtherSessions() }.map { it.revoked }
    }

    suspend fun revokeAllSessions(): Result<Unit> {
        val result = executeCsrfProtectedMutation { api.revokeAllSessions() }
        if (result.isSuccess) {
            sessionMutex.withLock {
                clearAllSessionStateLocked()
            }
        }
        return result.map { }
    }

    suspend fun getSecurityActivity(): Result<List<SecurityEventDto>> {
        return executeApiCall { api.getSecurityActivity() }.map { it.events }
    }

    private suspend fun clearAllSessionStateLocked() {
        cachedCsrfToken = null
        cookieJar.clearAll()
        sessionManager.clearSession()
        _sessionStateFlow.value = BackendSessionState.Unauthenticated
    }

    private suspend fun <T> executeCsrfProtectedMutation(
        call: suspend () -> Response<T>
    ): Result<T> {
        val first = executeApiCall(call)
        val firstEx = first.exceptionOrNull() as? FastApiAuthException
        if (first.isFailure && firstEx?.isCsrfError == true) {
            val refresh = bootstrapSession()
            if (refresh.isSuccess) {
                return executeApiCall(call)
            }
        }
        return first
    }

    private suspend fun <T> executeApiCall(
        call: suspend () -> Response<T>
    ): Result<T> {
        return try {
            val resp = call()
            if (resp.isSuccessful) {
                @Suppress("UNCHECKED_CAST")
                val body = resp.body() ?: (Unit as? T)
                if (body != null) {
                    Result.success(body)
                } else {
                    Result.failure(
                        FastApiAuthException(
                            statusCode = resp.code(),
                            detail = "Empty response body",
                            messageEn = "Server returned an empty response.",
                            messageAr = "أعاد الخادم استجابة فارغة."
                        )
                    )
                }
            } else {
                if (resp.code() == 401) {
                    val path = resp.raw().request.url.encodedPath
                    if (!path.endsWith("/login") && !path.endsWith("/verify-email") && !path.endsWith("/password-reset/confirm")) {
                        sessionMutex.withLock { clearAllSessionStateLocked() }
                    }
                }
                Result.failure(mapHttpError(resp))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(mapNetworkError(e))
        } catch (e: Exception) {
            Result.failure(mapUnexpectedError(e))
        }
    }

    private fun <T> mapHttpError(
        resp: Response<T>,
        isLoginEndpoint: Boolean = false
    ): FastApiAuthException {
        val code = resp.code()
        val rawErr = runCatching { resp.errorBody()?.string() }.getOrNull()
        val detail = FastApiErrorParser.extractDetail(rawErr)
        val retryAfter = resp.headers()["Retry-After"]?.trim()

        val isMfa = code == 403 && detail?.contains("MFA", ignoreCase = true) == true
        val isCsrf = code == 403 && detail?.contains("csrf", ignoreCase = true) == true
        val isRateLimited = code == 429
        val isUnavailable = code == 503

        val (en, ar) = when {
            code == 401 && isLoginEndpoint -> Pair(
                "Invalid email or password, or your email has not been verified yet.",
                "البريد الإلكتروني أو كلمة المرور غير صحيحة، أو لم يتم تأكيد البريد الإلكتروني بعد."
            )
            code == 401 -> Pair(
                "Your session expired or the verification code is invalid.",
                "انتهت صلاحية الجلسة أو أن رمز التحقق غير صالح."
            )
            isMfa -> Pair(
                "Senior administration accounts require MFA enrollment before signing in here.",
                "حسابات الإدارة العليا تتطلب تفعيل المصادقة الثنائية (MFA) قبل تسجيل الدخول."
            )
            isCsrf -> Pair(
                "Security token mismatch (CSRF). Please try again.",
                "عدم تطابق رمز الحماية (CSRF). حاول مرة أخرى."
            )
            code == 403 -> Pair(
                detail ?: "Request forbidden by backend security policy (Origin or role check).",
                detail ?: "تم رفض الطلب وفق سياسة الأمان في الخادم."
            )
            code == 400 -> Pair(
                detail ?: "Invalid request input or expired verification code.",
                detail ?: "المدخلات غير صالحة أو انتهت صلاحية الرمز."
            )
            code == 404 -> Pair(
                detail ?: "Requested record or session was not found.",
                detail ?: "العنصر أو الجلسة المطلوبة غير موجودة."
            )
            code == 422 -> Pair(
                detail ?: "Please check all fields (password needs 8+ chars with letter, digit & symbol).",
                detail ?: "يرجى مراجعة الحقول (كلمة المرور 8+ أحرف مع حرف ورقم ورمز خاص)."
            )
            code == 429 -> {
                val waitHintEn = retryAfter?.let { " Try again in ${it}s." } ?: ""
                val waitHintAr = retryAfter?.let { " حاول بعد $it ثانية." } ?: ""
                Pair(
                    "Too many requests. Please slow down.$waitHintEn",
                    "طلبات كثيرة متتالية. يرجى الانتظار قليلاً.$waitHintAr"
                )
            }
            code == 503 -> Pair(
                "Backend authentication protection service is temporarily unavailable. Please retry shortly.",
                "خدمة الحماية في خادم المصادقة متوقفة مؤقتاً. يرجى المحاولة بعد قليل."
            )
            else -> Pair(
                detail ?: "Authentication server error ($code).",
                detail ?: "خطأ في خادم المصادقة ($code)."
            )
        }

        return FastApiAuthException(
            statusCode = code,
            detail = detail,
            messageEn = en,
            messageAr = ar,
            isMfaRequired = isMfa,
            isRateLimited = isRateLimited,
            isServiceUnavailable = isUnavailable,
            isCsrfError = isCsrf
        )
    }

    private fun mapNetworkError(e: IOException): FastApiAuthException {
        return FastApiAuthException(
            statusCode = -1,
            detail = e.message,
            messageEn = "Unable to reach NovaLearn server (${BuildConfig.API_BASE_URL}). Check network or server URL.",
            messageAr = "تعذر الاتصال بخادم NovaLearn (${BuildConfig.API_BASE_URL}). تأكد من الشبكة أو رابط الخادم."
        )
    }

    private fun mapUnexpectedError(e: Exception): FastApiAuthException {
        return FastApiAuthException(
            statusCode = -1,
            detail = e.message,
            messageEn = e.localizedMessage ?: "Unexpected authentication error.",
            messageAr = e.localizedMessage ?: "حدث خطأ غير متوقع أثناء المصادقة."
        )
    }

    private fun SessionUserDto.toDomain(): BackendSessionUser {
        return BackendSessionUser(
            id = id,
            fullName = fullName,
            email = email,
            status = status,
            emailVerified = emailVerified,
            createdAt = createdAt,
            roles = roles
        )
    }

    companion object {
        @Volatile
        private var instance: NovaAuthRepository? = null

        fun getInstance(context: Context): NovaAuthRepository {
            instance?.let { return it }
            return synchronized(this) {
                instance?.let { return it }
                val appContext = context.applicationContext
                val sessionManager = SecureSessionManager(appContext)
                val cookieJar = PersistentSessionCookieJar(sessionManager)
                var repoRef: NovaAuthRepository? = null
                val api = SessionNetworkClient.createAuthApi(
                    baseUrl = BuildConfig.API_BASE_URL,
                    clientOrigin = BuildConfig.API_CLIENT_ORIGIN,
                    cookieJar = cookieJar,
                    csrfTokenProvider = { repoRef?.currentCsrfToken() }
                )
                NovaAuthRepository(
                    sessionManager = sessionManager,
                    cookieJar = cookieJar,
                    api = api
                ).also {
                    repoRef = it
                    instance = it
                }
            }
        }
    }
}
