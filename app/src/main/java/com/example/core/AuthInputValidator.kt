package com.example.core

data class PasswordValidationResult(
    val isLengthValid: Boolean,
    val hasLetter: Boolean,
    val hasDigit: Boolean,
    val hasSymbol: Boolean
) {
    val isValid: Boolean
        get() = isLengthValid && hasLetter && hasDigit && hasSymbol
}

/**
 * Input validation rules mirrored strictly from FastAPI backend:
 * - app/core/identity.py (normalize_email)
 * - app/core/security.py (validate_password_policy: 8..128 chars, >=1 letter, >=1 digit, >=1 Unicode P/S symbol)
 * - app/schemas/auth.py (full_name 1..150, email 3..254, code ^[0-9]{6}$)
 */
object AuthInputValidator {
    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9.!#\$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$"
    )
    private val OTP_REGEX = Regex("^[0-9]{6}$")

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun isValidEmail(raw: String): Boolean {
        val clean = normalizeEmail(raw)
        if (clean.length !in 3..254) return false
        if (clean.any { it.isWhitespace() }) return false
        return EMAIL_REGEX.matches(clean)
    }

    fun isValidFullName(raw: String): Boolean {
        val clean = raw.trim()
        return clean.length in 1..150
    }

    fun isValidOtpCode(raw: String): Boolean = OTP_REGEX.matches(raw.trim())

    fun validatePassword(rawPassword: String): PasswordValidationResult {
        // Deliberately do NOT trim: leading/trailing spaces are part of the password in FastAPI.
        val isLengthValid = rawPassword.length in 8..128
        var hasLetter = false
        var hasDigit = false
        var hasSymbol = false

        val iterator = rawPassword.codePoints().iterator()
        while (iterator.hasNext()) {
            val cp = iterator.nextInt()
            if (Character.isLetter(cp)) hasLetter = true
            if (Character.isDigit(cp)) hasDigit = true
            if (isUnicodePunctuationOrSymbol(Character.getType(cp))) hasSymbol = true
        }

        return PasswordValidationResult(
            isLengthValid = isLengthValid,
            hasLetter = hasLetter,
            hasDigit = hasDigit,
            hasSymbol = hasSymbol
        )
    }

    private fun isUnicodePunctuationOrSymbol(charType: Int): Boolean {
        return when (charType) {
            Character.DASH_PUNCTUATION.toInt(),
            Character.START_PUNCTUATION.toInt(),
            Character.END_PUNCTUATION.toInt(),
            Character.CONNECTOR_PUNCTUATION.toInt(),
            Character.OTHER_PUNCTUATION.toInt(),
            Character.INITIAL_QUOTE_PUNCTUATION.toInt(),
            Character.FINAL_QUOTE_PUNCTUATION.toInt(),
            Character.MATH_SYMBOL.toInt(),
            Character.CURRENCY_SYMBOL.toInt(),
            Character.MODIFIER_SYMBOL.toInt(),
            Character.OTHER_SYMBOL.toInt() -> true
            else -> false
        }
    }
}
