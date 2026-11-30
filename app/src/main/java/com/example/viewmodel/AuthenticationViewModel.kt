package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AuthInputValidator
import com.example.core.PasswordValidationResult
import com.example.core.RememberedAccountHint
import com.example.data.FastApiAuthException
import com.example.data.NovaAuthRepository
import com.example.model.NovaWorld
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    REGISTER,
    LOGIN,
    RECOVERY
}

enum class AuthOtpStep {
    FORM_INPUT,
    OTP_INPUT
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val step: AuthOtpStep = AuthOtpStep.FORM_INPUT,
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val selectedStage: NovaWorld = NovaWorld.SCHOOL,
    val otpCode: String = "",
    val newPassword: String = "",
    val confirmNewPassword: String = "",
    val knownAccounts: List<RememberedAccountHint> = emptyList(),
    val passwordValidation: PasswordValidationResult = AuthInputValidator.validatePassword(""),
    val newPasswordValidation: PasswordValidationResult = AuthInputValidator.validatePassword(""),
    val isLoadingOtp: Boolean = false,
    val isLoadingGoogle: Boolean = false,
    val isLoadingLogin: Boolean = false,
    val resendSecondsRemaining: Int = 0,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class AuthenticationViewModel internal constructor(
    application: Application,
    private val authRepository: NovaAuthRepository
) : AndroidViewModel(application) {

    @Suppress("unused")
    constructor(application: Application) : this(
        application = application,
        authRepository = NovaAuthRepository.getInstance(application.applicationContext)
    )

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    init {
        refreshKnownAccounts()
    }

    fun refreshKnownAccounts() {
        viewModelScope.launch {
            val hints = authRepository.getRememberedHints()
            _uiState.update { state ->
                val defaultMode = if (hints.isEmpty() && state.email.isBlank() && state.fullName.isBlank()) {
                    AuthMode.REGISTER
                } else {
                    state.mode
                }
                state.copy(
                    knownAccounts = hints,
                    mode = defaultMode
                )
            }
        }
    }

    fun selectMode(mode: AuthMode) {
        countdownJob?.cancel()
        _uiState.update {
            it.copy(
                mode = mode,
                step = AuthOtpStep.FORM_INPUT,
                otpCode = "",
                resendSecondsRemaining = 0,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun updateFullName(value: String) {
        _uiState.update { it.copy(fullName = value, errorMessage = null, infoMessage = null) }
    }

    fun updateEmail(value: String) {
        _uiState.update {
            it.copy(
                email = value,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun selectKnownAccountHint(hint: RememberedAccountHint) {
        _uiState.update {
            it.copy(
                email = hint.email,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun updatePassword(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordValidation = AuthInputValidator.validatePassword(value),
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun updateConfirmPassword(value: String) {
        _uiState.update { it.copy(confirmPassword = value, errorMessage = null, infoMessage = null) }
    }

    fun selectStage(stage: NovaWorld) {
        _uiState.update { it.copy(selectedStage = stage, errorMessage = null) }
    }

    fun updateOtpCode(value: String) {
        val digitsOnly = value.filter { it in '0'..'9' }.take(6)
        _uiState.update { it.copy(otpCode = digitsOnly, errorMessage = null) }
    }

    fun updateNewPassword(value: String) {
        _uiState.update {
            it.copy(
                newPassword = value,
                newPasswordValidation = AuthInputValidator.validatePassword(value),
                errorMessage = null
            )
        }
    }

    fun updateConfirmNewPassword(value: String) {
        _uiState.update { it.copy(confirmNewPassword = value, errorMessage = null) }
    }

    fun editFormInputs() {
        countdownJob?.cancel()
        _uiState.update {
            it.copy(
                step = AuthOtpStep.FORM_INPUT,
                otpCode = "",
                resendSecondsRemaining = 0,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    /**
     * Google Sign-In stays disabled for production navigation until FastAPI adds
     * an identity unification endpoint (/api/v1/auth/google) to issue a backend session.
     */
    fun notifyGoogleSignInPendingBackendUnification(isArabic: Boolean) {
        _uiState.update {
            it.copy(
                isLoadingGoogle = false,
                infoMessage = if (isArabic) {
                    "تم إيقاف الدخول المباشر عبر Google مؤقتاً حتى استكمال ربط التحقق من توكن Google داخل خادم FastAPI لضمان توحيد الحسابات والصلاحيات. يرجى التسجيل أو الدخول بالبريد الإلكتروني وكلمة المرور أعلاه."
                } else {
                    "Google Sign-In is temporarily paused pending FastAPI token verification unification so all accounts share one backend identity. Please sign in or register with email & password above."
                },
                errorMessage = null
            )
        }
    }

    fun setErrorMessage(message: String?) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun resetForSignedOut() {
        countdownJob?.cancel()
        viewModelScope.launch {
            val hints = authRepository.getRememberedHints()
            _uiState.value = AuthUiState(
                mode = if (hints.isEmpty()) AuthMode.REGISTER else AuthMode.LOGIN,
                knownAccounts = hints
            )
        }
    }

    /**
     * Step 1 of Registration: validates inputs against FastAPI policy and calls POST /api/v1/auth/register.
     */
    fun sendRegistrationOtp(isArabic: Boolean) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle || state.isLoadingLogin) return

        val cleanName = state.fullName.trim()
        val cleanEmail = AuthInputValidator.normalizeEmail(state.email)
        if (!AuthInputValidator.isValidFullName(cleanName)) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "يرجى إدخال اسمك الكامل (من 1 إلى 150 حرفاً)."
                    else "Please enter your full name (1 to 150 characters)."
                )
            }
            return
        }
        if (!AuthInputValidator.isValidEmail(cleanEmail)) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "يرجى إدخال بريد إلكتروني صحيح."
                    else "Please enter a valid email address."
                )
            }
            return
        }
        val pwCheck = AuthInputValidator.validatePassword(state.password)
        if (!pwCheck.isValid) {
            _uiState.update {
                it.copy(
                    errorMessage = passwordPolicyErrorText(pwCheck, isArabic)
                )
            }
            return
        }
        if (state.password != state.confirmPassword) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "كلمتا المرور غير متطابقتين."
                    else "Passwords do not match."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoadingOtp = true,
                errorMessage = null,
                infoMessage = null,
                email = cleanEmail,
                fullName = cleanName
            )
        }
        viewModelScope.launch {
            val result = authRepository.register(
                fullName = cleanName,
                email = cleanEmail,
                password = state.password,
                selectedStage = state.selectedStage
            )
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        step = AuthOtpStep.OTP_INPUT,
                        otpCode = "",
                        errorMessage = null,
                        infoMessage = if (isArabic) {
                            "تم قبول طلب التسجيل وإرسال رمز التأكيد إلى بريدك (إذا كان البريد متاحاً)."
                        } else {
                            result.getOrNull()?.message?.takeIf { m -> m.isNotBlank() }
                                ?: "Verification code sent if the address can be registered."
                        }
                    )
                }
                startResendCountdown()
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        errorMessage = formatAuthError(result.exceptionOrNull(), isArabic)
                    )
                }
            }
        }
    }

    /**
     * Step 2 of Registration: POST /api/v1/auth/verify-email -> POST /login -> POST /session/bootstrap.
     */
    fun verifyRegistrationOtpAndSave(
        invalidOtpError: String,
        isArabic: Boolean,
        onAuthSuccess: () -> Unit
    ) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle || state.isLoadingLogin) return
        val cleanOtp = state.otpCode.trim()
        if (!AuthInputValidator.isValidOtpCode(cleanOtp)) {
            _uiState.update { it.copy(errorMessage = invalidOtpError) }
            return
        }

        _uiState.update { it.copy(isLoadingOtp = true, errorMessage = null, infoMessage = null) }
        viewModelScope.launch {
            try {
                val cleanEmail = AuthInputValidator.normalizeEmail(state.email)
                val res = authRepository.verifyEmailAndSignIn(
                    email = cleanEmail,
                    code = cleanOtp,
                    password = state.password,
                    fullNameFallback = state.fullName.trim()
                )
                if (res.isSuccess) {
                    countdownJob?.cancel()
                    _uiState.update {
                        it.copy(
                            isLoadingOtp = false,
                            password = "",
                            confirmPassword = "",
                            otpCode = "",
                            errorMessage = null
                        )
                    }
                    onAuthSuccess()
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingOtp = false,
                            errorMessage = formatAuthError(res.exceptionOrNull(), isArabic)
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    /**
     * Login via FastAPI: POST /api/v1/auth/login + POST /api/v1/auth/session/bootstrap.
     */
    fun signInWithEmailPassword(
        isArabic: Boolean,
        onAuthSuccess: () -> Unit
    ) {
        val state = _uiState.value
        if (state.isLoadingLogin || state.isLoadingOtp || state.isLoadingGoogle) return

        val cleanEmail = AuthInputValidator.normalizeEmail(state.email)
        if (!AuthInputValidator.isValidEmail(cleanEmail)) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "يرجى إدخال بريد إلكتروني صحيح."
                    else "Please enter a valid email address."
                )
            }
            return
        }
        if (state.password.isEmpty() || state.password.length > 128) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "يرجى إدخال كلمة المرور (بحد أقصى 128 حرفاً)."
                    else "Please enter your password (up to 128 characters)."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoadingLogin = true,
                errorMessage = null,
                infoMessage = null,
                email = cleanEmail
            )
        }
        viewModelScope.launch {
            val res = authRepository.login(cleanEmail, state.password)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoadingLogin = false,
                        password = "",
                        errorMessage = null
                    )
                }
                onAuthSuccess()
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingLogin = false,
                        errorMessage = formatAuthError(res.exceptionOrNull(), isArabic)
                    )
                }
            }
        }
    }

    /**
     * Step 1 of Password Reset: POST /api/v1/auth/password-reset/request.
     */
    fun sendRecoveryOtp(isArabic: Boolean) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle || state.isLoadingLogin) return
        val cleanEmail = AuthInputValidator.normalizeEmail(state.email)
        if (!AuthInputValidator.isValidEmail(cleanEmail)) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "يرجى إدخال بريد إلكتروني صحيح لإرسال رمز إعادة التعيين."
                    else "Please enter a valid email address to request a reset code."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoadingOtp = true,
                errorMessage = null,
                infoMessage = null,
                email = cleanEmail
            )
        }
        viewModelScope.launch {
            val result = authRepository.requestPasswordReset(cleanEmail)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        step = AuthOtpStep.OTP_INPUT,
                        otpCode = "",
                        errorMessage = null,
                        infoMessage = if (isArabic) {
                            "تم إرسال رمز إعادة التعيين (إذا كان الحساب مسجلاً ومفعلاً)."
                        } else {
                            result.getOrNull()?.message?.takeIf { m -> m.isNotBlank() }
                                ?: "If your account exists and is verified, a reset code has been sent."
                        }
                    )
                }
                startResendCountdown()
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        errorMessage = formatAuthError(result.exceptionOrNull(), isArabic)
                    )
                }
            }
        }
    }

    /**
     * Step 2 of Password Reset: POST /api/v1/auth/password-reset/confirm, then attempts login.
     */
    fun verifyRecoveryOtpAndReset(
        invalidOtpError: String,
        isArabic: Boolean,
        onAuthSuccess: () -> Unit
    ) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle || state.isLoadingLogin) return
        val cleanOtp = state.otpCode.trim()
        if (!AuthInputValidator.isValidOtpCode(cleanOtp)) {
            _uiState.update { it.copy(errorMessage = invalidOtpError) }
            return
        }

        val pwCheck = AuthInputValidator.validatePassword(state.newPassword)
        if (!pwCheck.isValid) {
            _uiState.update {
                it.copy(errorMessage = passwordPolicyErrorText(pwCheck, isArabic))
            }
            return
        }
        if (state.newPassword != state.confirmNewPassword) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "كلمتا المرور الجديدتان غير متطابقتين."
                    else "New passwords do not match."
                )
            }
            return
        }

        _uiState.update { it.copy(isLoadingOtp = true, errorMessage = null, infoMessage = null) }
        viewModelScope.launch {
            try {
                val cleanEmail = AuthInputValidator.normalizeEmail(state.email)
                val confirmRes = authRepository.confirmPasswordReset(
                    email = cleanEmail,
                    code = cleanOtp,
                    newPassword = state.newPassword
                )
                if (confirmRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            isLoadingOtp = false,
                            errorMessage = formatAuthError(confirmRes.exceptionOrNull(), isArabic)
                        )
                    }
                    return@launch
                }

                // Auto-login immediately using the newly confirmed password
                val loginRes = authRepository.login(cleanEmail, state.newPassword)
                countdownJob?.cancel()
                if (loginRes.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isLoadingOtp = false,
                            otpCode = "",
                            newPassword = "",
                            confirmNewPassword = "",
                            errorMessage = null
                        )
                    }
                    onAuthSuccess()
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingOtp = false,
                            mode = AuthMode.LOGIN,
                            step = AuthOtpStep.FORM_INPUT,
                            otpCode = "",
                            newPassword = "",
                            confirmNewPassword = "",
                            infoMessage = if (isArabic) {
                                "تم تعيين كلمة المرور الجديدة بنجاح! يمكنك تسجيل الدخول الآن."
                            } else {
                                "Password reset completed! Sign in with your new password."
                            }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun resendOtp(isArabic: Boolean) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle || state.isLoadingLogin || state.resendSecondsRemaining > 0) return
        val cleanEmail = AuthInputValidator.normalizeEmail(state.email)
        if (!AuthInputValidator.isValidEmail(cleanEmail)) return

        _uiState.update { it.copy(isLoadingOtp = true, errorMessage = null) }
        viewModelScope.launch {
            val result = when (state.mode) {
                AuthMode.REGISTER -> authRepository.resendVerification(cleanEmail)
                AuthMode.RECOVERY -> authRepository.requestPasswordReset(cleanEmail)
                AuthMode.LOGIN -> return@launch
            }
            if (result.isSuccess) {
                _uiState.update { it.copy(isLoadingOtp = false, errorMessage = null) }
                startResendCountdown()
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        errorMessage = formatAuthError(result.exceptionOrNull(), isArabic)
                    )
                }
            }
        }
    }

    private fun startResendCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (sec in 60 downTo 1) {
                _uiState.update { it.copy(resendSecondsRemaining = sec) }
                delay(1000L)
            }
            _uiState.update { it.copy(resendSecondsRemaining = 0) }
        }
    }

    private fun passwordPolicyErrorText(check: PasswordValidationResult, isArabic: Boolean): String {
        val missing = buildList {
            if (!check.isLengthValid) add(if (isArabic) "8 إلى 128 حرفاً" else "8–128 characters")
            if (!check.hasLetter) add(if (isArabic) "حرفاً واحداً على الأقل" else "at least 1 letter")
            if (!check.hasDigit) add(if (isArabic) "رقماً واحداً على الأقل" else "at least 1 digit")
            if (!check.hasSymbol) add(if (isArabic) "رمزاً خاصاً (مثل ! @ # _)" else "at least 1 symbol (e.g. !@#_)")
        }
        return if (isArabic) {
            "كلمة المرور يجب أن تحتوي على: ${missing.joinToString("، ")}."
        } else {
            "Password must include: ${missing.joinToString(", ")}."
        }
    }

    private fun formatAuthError(error: Throwable?, isArabic: Boolean): String {
        return when (error) {
            is FastApiAuthException -> error.localizedMessage(isArabic)
            else -> error?.localizedMessage
                ?: if (isArabic) "حدث خطأ غير متوقع أثناء المصادقة." else "Unexpected authentication error."
        }
    }
}
