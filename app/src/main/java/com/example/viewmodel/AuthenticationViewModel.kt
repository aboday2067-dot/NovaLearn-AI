package com.example.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BrevoOtpAuthService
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

enum class AuthOtpStep {
    EMAIL_INPUT,
    OTP_INPUT
}

data class AuthUiState(
    val step: AuthOtpStep = AuthOtpStep.EMAIL_INPUT,
    val email: String = "",
    val otpCode: String = "",
    val isLoadingOtp: Boolean = false,
    val isLoadingGoogle: Boolean = false,
    val resendSecondsRemaining: Int = 0,
    val errorMessage: String? = null
)

class AuthenticationViewModel(
    private val otpAuthService: BrevoOtpAuthService = BrevoOtpAuthService()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    fun updateEmail(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun updateOtpCode(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otpCode = digitsOnly, errorMessage = null) }
    }

    fun editEmail() {
        countdownJob?.cancel()
        _uiState.update {
            it.copy(
                step = AuthOtpStep.EMAIL_INPUT,
                otpCode = "",
                resendSecondsRemaining = 0,
                errorMessage = null
            )
        }
    }

    fun setGoogleLoading(loading: Boolean) {
        _uiState.update {
            it.copy(
                isLoadingGoogle = loading,
                errorMessage = if (loading) null else it.errorMessage
            )
        }
    }

    fun setErrorMessage(message: String?) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun resetForSignedOut() {
        countdownJob?.cancel()
        _uiState.value = AuthUiState()
    }

    fun sendOtp(
        invalidEmailError: String,
        isArabic: Boolean
    ) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle) return
        val trimmedEmail = state.email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.update { it.copy(errorMessage = invalidEmailError) }
            return
        }

        _uiState.update { it.copy(isLoadingOtp = true, errorMessage = null, email = trimmedEmail) }
        viewModelScope.launch {
            val result = otpAuthService.sendOtp(trimmedEmail)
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
                val raw = result.exceptionOrNull()?.localizedMessage
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        errorMessage = mapOtpError(raw, isArabic)
                    )
                }
            }
        }
    }

    fun resendOtp(isArabic: Boolean) {
        val state = _uiState.value
        if (state.isLoadingOtp || state.isLoadingGoogle || state.resendSecondsRemaining > 0) return
        val trimmedEmail = state.email.trim()
        if (trimmedEmail.isEmpty()) return

        _uiState.update { it.copy(isLoadingOtp = true, errorMessage = null) }
        viewModelScope.launch {
            val result = otpAuthService.sendOtp(trimmedEmail)
            if (result.isSuccess) {
                _uiState.update { it.copy(isLoadingOtp = false, errorMessage = null) }
                startResendCountdown()
            } else {
                val raw = result.exceptionOrNull()?.localizedMessage
                _uiState.update {
                    it.copy(
                        isLoadingOtp = false,
                        errorMessage = mapOtpError(raw, isArabic)
                    )
                }
            }
        }
    }

    fun verifyOtpAndSignIn(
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
                val verifyResult = otpAuthService.verifyOtp(state.email.trim(), cleanOtp)
                if (verifyResult.isFailure) {
                    val raw = verifyResult.exceptionOrNull()?.localizedMessage
                    _uiState.update {
                        it.copy(
                            isLoadingOtp = false,
                            errorMessage = mapOtpError(raw, isArabic)
                        )
                    }
                    return@launch
                }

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
