package com.example.core

import java.security.MessageDigest
import java.security.SecureRandom

object PasswordCryptoHelper {
    private const val SALT_BYTES = 16

    fun hashPassword(rawPassword: String): Pair<String, String> {
        val saltBytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(saltBytes)
        val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
        val hashHex = computeSha256Hex(saltHex, rawPassword)
        return saltHex to hashHex
    }

    fun verifyPassword(rawPassword: String, saltHex: String?, expectedHashHex: String?): Boolean {
        if (saltHex.isNullOrBlank() || expectedHashHex.isNullOrBlank()) return false
        val actual = computeSha256Hex(saltHex, rawPassword)
        return constantTimeEquals(actual, expectedHashHex)
    }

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

    private fun computeSha256Hex(saltHex: String, rawPassword: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$saltHex:$rawPassword".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
