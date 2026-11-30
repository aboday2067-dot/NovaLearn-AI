package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AuthInputValidator
import com.example.core.PasswordValidationResult
import com.example.data.FastApiAuthException
import com.example.data.NovaAuthRepository
import com.example.data.network.SecurityEventDto
import com.example.data.network.SessionItemDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileSecurityUiState(
    val isLoadingSessions: Boolean = false,
    val sessions: List<SessionItemDto> = emptyList(),
    val sessionsError: String? = null,
    val isLoadingActivity: Boolean = false,
    val securityEvents: List<SecurityEventDto> = emptyList(),
    val activityError: String? = null,
    val isMutatingSession: Boolean = false,
    val isResettingPassword: Boolean = false,
    val resetStep: AuthOtpStep = AuthOtpStep.FORM_INPUT,
    val resetOtpCode: String = "",
    val resetNewPassword: String = "",
    val resetConfirmPassword: String = "",
    val newPasswordValidation: PasswordValidationResult = AuthInputValidator.validatePassword(""),
    val resetError: String? = null,
    val resetInfo: String? = null,
    val feedbackMessage: String? = null
)

class ProfileSecurityViewModel internal constructor(
    application: Application,
    private val authRepository: NovaAuthRepository
) : AndroidViewModel(application) {

    @Suppress("unused")
    constructor(application: Application) : this(
        application = application,
        authRepository = NovaAuthRepository.getInstance(application.applicationContext)
    )

    private val _uiState = MutableStateFlow(ProfileSecurityUiState())
    val uiState: StateFlow<ProfileSecurityUiState> = _uiState.asStateFlow()

    fun loadSecurityOverview(isArabic: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingSessions = true,
                    isLoadingActivity = true,
                    sessionsError = null,
                    activityError = null
                )
            }
            try {
                coroutineScope {
                    launch {
                        val res = authRepository.getSessions()
                        _uiState.update { state ->
                            if (res.isSuccess) {
                                state.copy(
                                    isLoadingSessions = false,
                                    sessions = res.getOrNull().orEmpty(),
                                    sessionsError = null
                                )
                            } else {
                                state.copy(
                                    isLoadingSessions = false,
                                    sessionsError = formatError(res.exceptionOrNull(), isArabic)
                                )
                            }
                        }
                    }
                    launch {
                        val res = authRepository.getSecurityActivity()
                        _uiState.update { state ->
                            if (res.isSuccess) {
                                state.copy(
                                    isLoadingActivity = false,
                                    securityEvents = res.getOrNull().orEmpty(),
                                    activityError = null
                                )
                            } else {
                                state.copy(
                                    isLoadingActivity = false,
                                    activityError = formatError(res.exceptionOrNull(), isArabic)
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun updateResetOtpCode(value: String) {
        val digits = value.filter { it in '0'..'9' }.take(6)
        _uiState.update { it.copy(resetOtpCode = digits, resetError = null) }
    }

    fun updateResetNewPassword(value: String) {
        _uiState.update {
            it.copy(
                resetNewPassword = value,
                newPasswordValidation = AuthInputValidator.validatePassword(value),
                resetError = null
            )
        }
    }

    fun updateResetConfirmPassword(value: String) {
        _uiState.update { it.copy(resetConfirmPassword = value, resetError = null) }
    }

    fun cancelPasswordReset() {
        _uiState.update {
            it.copy(
                resetStep = AuthOtpStep.FORM_INPUT,
                resetOtpCode = "",
                resetNewPassword = "",
                resetConfirmPassword = "",
                newPasswordValidation = AuthInputValidator.validatePassword(""),
                resetError = null,
                resetInfo = null
            )
        }
    }

    fun requestPasswordReset(email: String, isArabic: Boolean) {
        val cleanEmail = AuthInputValidator.normalizeEmail(email)
        if (!AuthInputValidator.isValidEmail(cleanEmail)) {
            _uiState.update {
                it.copy(
                    resetError = if (isArabic) "لا يتوفر بريد إلكتروني صالح في الجلسة الحالية."
                    else "No valid email address is associated with this session."
                )
            }
            return
        }
        if (_uiState.value.isResettingPassword) return

        _uiState.update { it.copy(isResettingPassword = true, resetError = null, resetInfo = null) }
        viewModelScope.launch {
            val res = authRepository.requestPasswordReset(cleanEmail)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        isResettingPassword = false,
                        resetStep = AuthOtpStep.OTP_INPUT,
                        resetOtpCode = "",
                        resetInfo = if (isArabic) {
                            "تم إرسال رمز إعادة التعيين إلى $cleanEmail."
                        } else {
                            "Reset code requested for $cleanEmail."
                        }
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isResettingPassword = false,
                        resetError = formatError(res.exceptionOrNull(), isArabic)
                    )
                }
            }
        }
    }

    fun confirmPasswordReset(email: String, isArabic: Boolean) {
        val state = _uiState.value
        if (state.isResettingPassword) return

        val cleanEmail = AuthInputValidator.normalizeEmail(email)
        val cleanOtp = state.resetOtpCode.trim()
        if (!AuthInputValidator.isValidOtpCode(cleanOtp)) {
            _uiState.update {
                it.copy(
                    resetError = if (isArabic) "يرجى إدخال رمز التحقق المكوّن من 6 أرقام."
                    else "Please enter the 6-digit verification code."
                )
            }
            return
        }
        val pwCheck = AuthInputValidator.validatePassword(state.resetNewPassword)
        if (!pwCheck.isValid) {
            _uiState.update {
                it.copy(
                    resetError = if (isArabic) {
                        "كلمة المرور يجب أن تحتوي على 8–128 حرفاً، وحرف، ورقم، ورمز خاص."
                    } else {
                        "Password must be 8–128 chars with a letter, digit, and symbol."
                    }
                )
            }
            return
        }
        if (state.resetNewPassword != state.resetConfirmPassword) {
            _uiState.update {
                it.copy(
                    resetError = if (isArabic) "كلمتا المرور غير متطابقتين."
                    else "Passwords do not match."
                )
            }
            return
        }

        _uiState.update { it.copy(isResettingPassword = true, resetError = null, resetInfo = null) }
        viewModelScope.launch {
            val res = authRepository.confirmPasswordReset(
                email = cleanEmail,
                code = cleanOtp,
                newPassword = state.resetNewPassword
            )
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        isResettingPassword = false,
                        resetStep = AuthOtpStep.FORM_INPUT,
                        resetOtpCode = "",
                        resetNewPassword = "",
                        resetConfirmPassword = "",
                        newPasswordValidation = AuthInputValidator.validatePassword(""),
                        resetInfo = if (isArabic) {
                            "تم تحديث كلمة المرور بنجاح على الخادم."
                        } else {
                            "Password updated successfully on server."
                        },
                        feedbackMessage = if (isArabic) {
                            "تم تحديث كلمة المرور بنجاح."
                        } else {
                            "Password updated successfully."
                        }
                    )
                }
                loadSecurityOverview(isArabic)
            } else {
                _uiState.update {
                    it.copy(
                        isResettingPassword = false,
                        resetError = formatError(res.exceptionOrNull(), isArabic)
                    )
                }
            }
        }
    }

    fun revokeSession(sessionId: String, isArabic: Boolean) {
        if (_uiState.value.isMutatingSession) return
        _uiState.update { it.copy(isMutatingSession = true) }
        viewModelScope.launch {
            val res = authRepository.revokeSession(sessionId)
            _uiState.update {
                it.copy(
                    isMutatingSession = false,
                    feedbackMessage = if (res.isSuccess) {
                        if (isArabic) "تم إنهاء الجلسة المحددة." else "Session revoked."
                    } else {
                        formatError(res.exceptionOrNull(), isArabic)
                    }
                )
            }
            if (res.isSuccess) {
                loadSecurityOverview(isArabic)
            }
        }
    }

    fun revokeOtherSessions(isArabic: Boolean) {
        if (_uiState.value.isMutatingSession) return
        _uiState.update { it.copy(isMutatingSession = true) }
        viewModelScope.launch {
            val res = authRepository.revokeOtherSessions()
            _uiState.update {
                it.copy(
                    isMutatingSession = false,
                    feedbackMessage = if (res.isSuccess) {
                        val count = res.getOrNull() ?: 0
                        if (isArabic) "تم إنهاء $count جلسة أخرى." else "Revoked $count other session(s)."
                    } else {
                        formatError(res.exceptionOrNull(), isArabic)
                    }
                )
            }
            if (res.isSuccess) {
                loadSecurityOverview(isArabic)
            }
        }
    }

    fun revokeAllSessions(isArabic: Boolean, onAllRevoked: () -> Unit) {
        if (_uiState.value.isMutatingSession) return
        _uiState.update { it.copy(isMutatingSession = true) }
        viewModelScope.launch {
            val res = authRepository.revokeAllSessions()
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        isMutatingSession = false,
                        sessions = emptyList(),
                        feedbackMessage = if (isArabic) "تم إنهاء جميع الجلسات." else "All sessions revoked."
                    )
                }
                onAllRevoked()
            } else {
                _uiState.update {
                    it.copy(
                        isMutatingSession = false,
                        feedbackMessage = formatError(res.exceptionOrNull(), isArabic)
                    )
                }
            }
        }
    }

    fun consumeFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun formatError(error: Throwable?, isArabic: Boolean): String {
        return when (error) {
            is FastApiAuthException -> error.localizedMessage(isArabic)
            else -> error?.localizedMessage
                ?: if (isArabic) "حدث خطأ غير متوقع." else "Unexpected error."
        }
    }
}
