package com.example.core

/**
 * Display-only email masking helper.
 * Password hashing and verification have moved exclusively to FastAPI (Argon2id).
 */
object PasswordCryptoHelper {
    fun maskEmail(email: String): String {
        val clean = email.trim().lowercase()
        val atIdx = clean.indexOf('@')
        if (atIdx <= 0) return "***"
        val local = clean.substring(0, atIdx)
        val domain = clean.substring(atIdx + 1)
        val maskedLocal = when {
            local.length <= 2 -> "${local.first()}***"
            else -> "${local.take(2)}***${local.last()}"
        }
        return "$maskedLocal@$domain"
    }
}
