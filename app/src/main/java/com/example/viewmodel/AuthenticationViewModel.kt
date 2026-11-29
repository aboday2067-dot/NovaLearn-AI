package com.example.viewmodel

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.LocalPasswordCheckResult
import com.example.core.PasswordCryptoHelper
import com.example.core.PendingPasswordResetData
import com.example.core.PendingRegistrationData
import com.example.core.PreferencesManager
import com.example.core.SavedAccountHint
import com.example.data.BrevoOtpAuthService
import com.example.model.NovaWorld
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class AuthMode {
    REGISTER,
    LOGIN,
    RECOVERY
}

enum class RecoverySubMode {
    FORGOT_PASSWORD,
    FORGOT_EMAIL
}

enum class AuthOtpStep {
    FORM_INPUT,
    OTP_INPUT
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val recoverySubMode: RecoverySubMode = RecoverySubMode.FORGOT_PASSWORD,
    val step: AuthOtpStep = AuthOtpStep.FORM_INPUT,
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val selectedStage: NovaWorld = NovaWorld.SCHOOL,
    val otpCode: String = "",
    val newPassword: String = "",
    val confirmNewPassword: String = "",
    val knownAccounts: List<SavedAccountHint> = emptyList(),
    val recoveredEmailDisplay: String? = null,
    val loginNeedsCloudSessionHint: Boolean = false,
    val isLoadingOtp: Boolean = false,
    val isLoadingGoogle: Boolean = false,
    val isLoadingLogin: Boolean = false,
    val resendSecondsRemaining: Int = 0,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class AuthenticationViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val otpAuthService = BrevoOtpAuthService()
    private val prefsManager = PreferencesManager(application.applicationContext)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    init {
        refreshKnownAccounts()
    }

    fun refreshKnownAccounts() {
        viewModelScope.launch {
            val hints = prefsManager.getKnownAccountHints()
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
                infoMessage = null,
                loginNeedsCloudSessionHint = false,
                recoveredEmailDisplay = null
            )
        }
    }

    fun selectRecoverySubMode(subMode: RecoverySubMode) {
        countdownJob?.cancel()
        _uiState.update {
            it.copy(
                recoverySubMode = subMode,
                step = AuthOtpStep.FORM_INPUT,
                otpCode = "",
                resendSecondsRemaining = 0,
                errorMessage = null,
                infoMessage = null,
                recoveredEmailDisplay = null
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
                infoMessage = null,
                loginNeedsCloudSessionHint = false
            )
        }
    }

    fun selectKnownAccountHint(hint: SavedAccountHint) {
        _uiState.update {
            it.copy(
                email = hint.email,
                errorMessage = null,
                infoMessage = null,
                loginNeedsCloudSessionHint = false
            )
        }
    }

    fun updatePassword(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                errorMessage = null,
                infoMessage = null,
                loginNeedsCloudSessionHint = false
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
        val digitsOnly = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otpCode = digitsOnly, errorMessage = null) }
    }

    fun updateNewPassword(value: String) {
        _uiState.update { it.copy(newPassword = value, errorMessage = null) }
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

    fun setGoogleLoading(loading: Boolean) {
        _uiState.update {
            it.copy(
                isLoadingGoogle = loading,
                errorMessage = if (loading) null else it.errorMessage,
                loginNeedsCloudSessionHint = false
            )
        }
    }

    fun setErrorMessage(message: String?) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun resetForSignedOut() {
        countdownJob?.cancel()
        viewModelScope.launch {
            val hints = prefsManager.getKnownAccountHints()
            _uiState.value = AuthUiState(
                mode = if (hints.isEmpty()) AuthMode.REGISTER else AuthMode.LOGIN,
                knownAccounts = hints
            )
        }
    }

    /**
     * Step 1 of First-Time Registration: validate Name, Email, Stage, Passwords, then send OTP via Brevo.
     */
    fun sendRegistrationOtp(isArabic: Boolean) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle || state.isLoadingLogin) return

        val cleanName = state.fullName.trim()
        val cleanEmail = state.email.trim().lowercase()
        if (cleanName.length < 2) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "يرجى إدخال اسمك الكامل (حرفين على الأقل)."
                    else "Please enter your full name (at least 2 characters)."
                )
            }
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "يرجى إدخال بريد إلكتروني صحيح."
                    else "Please enter a valid email address."
                )
            }
            return
        }
        if (state.password.length < 6) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "كلمة المرور يجب أن لا تقل عن 6 أحرف."
                    else "Password must be at least 6 characters."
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
            val result = otpAuthService.sendOtp(cleanEmail)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        step = AuthOtpStep.OTP_INPUT,
                        otpCode = "",
                        errorMessage = null
                    )
                }
                startResendCountdown()
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        errorMessage = mapOtpError(result.exceptionOrNull()?.localizedMessage, isArabic)
                    )
                }
            }
        }
    }

    /**
     * Step 2 of First-Time Registration: verify OTP, hash password, persist registration payload, sign in Firebase.
     */
    fun verifyRegistrationOtpAndSave(
        invalidOtpError: String,
        isArabic: Boolean,
        onAuthSuccess: () -> Unit
    ) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle) return
        val cleanOtp = state.otpCode.trim()
        if (cleanOtp.length != 6 || !cleanOtp.all { it.isDigit() }) {
            _uiState.update { it.copy(errorMessage = invalidOtpError) }
            return
        }

        _uiState.update { it.copy(isLoadingOtp = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val cleanEmail = state.email.trim().lowercase()
                val verifyResult = otpAuthService.verifyOtp(cleanEmail, cleanOtp)
                if (verifyResult.isFailure) {
                    _uiState.update {
                        it.copy(
                            isLoadingOtp = false,
                            errorMessage = mapOtpError(verifyResult.exceptionOrNull()?.localizedMessage, isArabic)
                        )
                    }
                    return@launch
                }

                val (salt, hash) = PasswordCryptoHelper.hashPassword(state.password)
                val cleanName = state.fullName.trim().ifBlank { cleanEmail.substringBefore("@") }
                prefsManager.saveKnownAccountCredential(
                    email = cleanEmail,
                    displayName = cleanName,
                    educationLevel = state.selectedStage,
                    passwordSalt = salt,
                    passwordHash = hash
                )
                prefsManager.setPendingRegistration(
                    PendingRegistrationData(
                        displayName = cleanName,
                        email = cleanEmail,
                        educationLevel = state.selectedStage,
                        passwordSalt = salt,
                        passwordHash = hash
                    )
                )

                val token = verifyResult.getOrThrow().customToken
                Firebase.auth.signInWithCustomToken(token).await()
                countdownJob?.cancel()
                _uiState.update { it.copy(isLoadingOtp = false, errorMessage = null) }
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        errorMessage = mapOtpError(e.localizedMessage, isArabic)
                    )
                }
            }
        }
    }

    /**
     * Returning Login WITHOUT sending OTP: validates Email + salted SHA-256 Password.
     * If verified and Firebase already has a token or silent Google Credential Manager token succeeds,
     * enters immediately; otherwise guides user honestly to resume their cloud session.
     */
    fun signInWithEmailPassword(
        isArabic: Boolean,
        trySilentCredentialSignIn: suspend () -> Boolean,
        onAuthSuccess: () -> Unit
    ) {
        val state = _uiState.value
        if (state.isLoadingLogin || state.isLoadingOtp || state.isLoadingGoogle) return

        val cleanEmail = state.email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "يرجى إدخال بريد إلكتروني صحيح."
                    else "Please enter a valid email address."
                )
            }
            return
        }
        if (state.password.isBlank()) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "يرجى إدخال كلمة المرور."
                    else "Please enter your password."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoadingLogin = true,
                errorMessage = null,
                infoMessage = null,
                loginNeedsCloudSessionHint = false
            )
        }
        viewModelScope.launch {
            when (val check = prefsManager.verifyKnownAccountPassword(cleanEmail, state.password)) {
                is LocalPasswordCheckResult.WrongPassword -> {
                    _uiState.update {
                        it.copy(
                            isLoadingLogin = false,
                            errorMessage = if (isArabic) {
                                "كلمة المرور غير صحيحة. يمكنك استعادتها من تبويب (استعادة)."
                            } else {
                                "Incorrect password. Use the Recover tab to reset it via OTP."
                            }
                        )
                    }
                }
                is LocalPasswordCheckResult.AccountNotFoundOnDevice -> {
                    _uiState.update {
                        it.copy(
                            isLoadingLogin = false,
                            errorMessage = if (isArabic) {
                                "لا يوجد حساب مسجل محلياً بهذا البريد على هذا الجهاز. إذا كنت مستخدماً جديداً اضغط (حساب جديد)، أو سجّل عبر Google أو استعد حسابك."
                            } else {
                                "No local credentials found for this email on this device. Tap Sign Up if you're new, use Google Sign-In, or Recover your account."
                            }
                        )
                    }
                }
                is LocalPasswordCheckResult.Verified -> {
                    if (Firebase.auth.currentUser != null || trySilentCredentialSignIn()) {
                        _uiState.update { it.copy(isLoadingLogin = false, errorMessage = null) }
                        onAuthSuccess()
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoadingLogin = false,
                                loginNeedsCloudSessionHint = true,
                                infoMessage = if (isArabic) {
                                    "تم التحقق من كلمة المرور (${check.displayName}) بنجاح! ولحماية بياناتك بعد تسجيل الخروج، استأنف الجلسة عبر Google أدناه أو عبر رمز الاستعادة."
                                } else {
                                    "Password verified for ${check.displayName}! To restore your encrypted cloud session after signing out, continue with Google below or use Account Recovery."
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Recovery OTP (only for Forgot Password OR Forgot Email).
     */
    fun sendRecoveryOtp(isArabic: Boolean) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle) return
        val cleanEmail = state.email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isArabic) "يرجى إدخال بريد إلكتروني صحيح لإرسال رمز الاستعادة."
                    else "Please enter a valid email address to send the recovery OTP."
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
            val result = otpAuthService.sendOtp(cleanEmail)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        step = AuthOtpStep.OTP_INPUT,
                        otpCode = "",
                        errorMessage = null
                    )
                }
                startResendCountdown()
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        errorMessage = mapOtpError(result.exceptionOrNull()?.localizedMessage, isArabic)
                    )
                }
            }
        }
    }

    fun verifyRecoveryOtpAndReset(
        invalidOtpError: String,
        isArabic: Boolean,
        onAuthSuccess: () -> Unit
    ) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle) return
        val cleanOtp = state.otpCode.trim()
        if (cleanOtp.length != 6 || !cleanOtp.all { it.isDigit() }) {
            _uiState.update { it.copy(errorMessage = invalidOtpError) }
            return
        }

        val resettingPassword = state.recoverySubMode == RecoverySubMode.FORGOT_PASSWORD ||
            state.newPassword.isNotBlank() ||
            state.confirmNewPassword.isNotBlank()

        if (resettingPassword) {
            if (state.newPassword.length < 6) {
                _uiState.update {
                    it.copy(
                        errorMessage = if (isArabic) "كلمة المرور الجديدة يجب أن لا تقل عن 6 أحرف."
                        else "New password must be at least 6 characters."
                    )
                }
                return
            }
            if (state.newPassword != state.confirmNewPassword) {
                _uiState.update {
                    it.copy(
                        errorMessage = if (isArabic) "كلمتا المرور غير متطابقتين."
                        else "New passwords do not match."
                    )
                }
                return
            }
        }

        _uiState.update { it.copy(isLoadingOtp = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val cleanEmail = state.email.trim().lowercase()
                val verifyResult = otpAuthService.verifyOtp(cleanEmail, cleanOtp)
                if (verifyResult.isFailure) {
                    _uiState.update {
                        it.copy(
                            isLoadingOtp = false,
                            errorMessage = mapOtpError(verifyResult.exceptionOrNull()?.localizedMessage, isArabic)
                        )
                    }
                    return@launch
                }

                if (resettingPassword) {
                    val (salt, hash) = PasswordCryptoHelper.hashPassword(state.newPassword)
                    prefsManager.updateKnownAccountPassword(
                        email = cleanEmail,
                        passwordSalt = salt,
                        passwordHash = hash
                    )
                    prefsManager.setPendingPasswordReset(
                        PendingPasswordResetData(
                            email = cleanEmail,
                            passwordSalt = salt,
                            passwordHash = hash
                        )
                    )
                }

                val token = verifyResult.getOrThrow().customToken
                Firebase.auth.signInWithCustomToken(token).await()
                countdownJob?.cancel()
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        recoveredEmailDisplay = cleanEmail,
                        errorMessage = null
                    )
                }
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        errorMessage = mapOtpError(e.localizedMessage, isArabic)
                    )
                }
            }
        }
    }

    fun resendOtp(isArabic: Boolean) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle || state.resendSecondsRemaining > 0) return
        val trimmedEmail = state.email.trim().lowercase()
        if (trimmedEmail.isEmpty()) return

        _uiState.update { it.copy(isLoadingOtp = true, errorMessage = null) }
        viewModelScope.launch {
            val result = otpAuthService.sendOtp(trimmedEmail)
            if (result.isSuccess) {
                _uiState.update { it.copy(isLoadingOtp = false, errorMessage = null) }
                startResendCountdown()
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        errorMessage = mapOtpError(result.exceptionOrNull()?.localizedMessage, isArabic)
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

    private fun mapOtpError(raw: String?, isArabic: Boolean): String {
        val msg = raw.orEmpty()
        return when {
            msg.contains("Invalid email", ignoreCase = true) ->
                if (isArabic) "البريد الإلكتروني غير صالح." else "Invalid email address."
            msg.contains("Wait 60 seconds", ignoreCase = true) ->
                if (isArabic) "يرجى الانتظار 60 ثانية قبل إعادة الإرسال." else "Please wait 60 seconds before resending."
            msg.contains("OTP expired or not found", ignoreCase = true) ->
                if (isArabic) "انتهت صلاحية الرمز أو لم يُطلب بعد. أرسل رمزًا جديدًا." else "OTP expired or not found. Please request a new code."
            msg.contains("Too many attempts", ignoreCase = true) ->
                if (isArabic) "محاولات كثيرة خاطئة. اطلب رمزًا جديدًا." else "Too many incorrect attempts. Please request a new code."
            msg.contains("Invalid OTP", ignoreCase = true) ->
                if (isArabic) "رمز التحقق غير صحيح. تأكد من الأرقام الستة." else "Invalid OTP code. Please double-check all 6 digits."
            msg.contains("Brevo error", ignoreCase = true) ->
                if (isArabic) "تعذر إرسال البريد عبر Brevo. تأكد من تفعيل المرسل ومفتاح API في الخادم." else "Brevo email delivery failed. Check sender verification and API key on server."
            msg.contains("timeout", ignoreCase = true) ->
                if (isArabic) "استغرق الخادم وقتًا طويلًا للاستيقاظ. حاول مرة أخرى الآن." else "Server timed out waking up. Please try again now."
            msg.isNotBlank() -> msg
            else -> if (isArabic) "حدث خطأ غير متوقع أثناء التحقق." else "Unexpected authentication error."
        }
    }
}
