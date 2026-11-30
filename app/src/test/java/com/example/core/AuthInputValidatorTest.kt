package com.example.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthInputValidatorTest {

    @Test
    fun `normalizeEmail trims whitespace and lowercases`() {
        assertEquals("student@novalearn.ai", AuthInputValidator.normalizeEmail("  Student@NovaLearn.AI \n"))
    }

    @Test
    fun `email validation rejects short, long, whitespace, and malformed addresses`() {
        assertTrue(AuthInputValidator.isValidEmail("a@b.co"))
        assertTrue(AuthInputValidator.isValidEmail("  USER+tag@sub.example.edu  "))
        assertFalse(AuthInputValidator.isValidEmail("a@b"))
        assertFalse(AuthInputValidator.isValidEmail("bad email@example.com"))
        assertFalse(AuthInputValidator.isValidEmail("${"a".repeat(245)}@example.com"))
    }

    @Test
    fun `full name validation mirrors 1 to 150 trimmed character bounds`() {
        assertFalse(AuthInputValidator.isValidFullName("   "))
        assertTrue(AuthInputValidator.isValidFullName("نوفا محمد"))
        assertTrue(AuthInputValidator.isValidFullName("a".repeat(150)))
        assertFalse(AuthInputValidator.isValidFullName("a".repeat(151)))
    }

    @Test
    fun `otp validation strictly requires 6 ASCII digits`() {
        assertTrue(AuthInputValidator.isValidOtpCode("049218"))
        assertTrue(AuthInputValidator.isValidOtpCode(" 123456 "))
        assertFalse(AuthInputValidator.isValidOtpCode("12345"))
        assertFalse(AuthInputValidator.isValidOtpCode("1234567"))
        assertFalse(AuthInputValidator.isValidOtpCode("12a456"))
    }

    @Test
    fun `password policy mirrors FastAPI length and Unicode category requirements`() {
        val valid = AuthInputValidator.validatePassword("Nova2026!")
        assertTrue(valid.isValid)

        val validArabicAndSymbol = AuthInputValidator.validatePassword("نوفا2026#")
        assertTrue(validArabicAndSymbol.isValid)

        val tooShort = AuthInputValidator.validatePassword("No1!abc")
        assertFalse(tooShort.isLengthValid)
        assertFalse(tooShort.isValid)

        val tooLong = AuthInputValidator.validatePassword("Ab1!" + "x".repeat(125))
        assertFalse(tooLong.isLengthValid)
        assertFalse(tooLong.isValid)

        val spaceNotSymbol = AuthInputValidator.validatePassword("Nova 2026")
        assertFalse(spaceNotSymbol.hasSymbol)
        assertFalse(spaceNotSymbol.isValid)

        val missingDigit = AuthInputValidator.validatePassword("NovaLearn!")
        assertFalse(missingDigit.hasDigit)
        assertFalse(missingDigit.isValid)

        val missingLetter = AuthInputValidator.validatePassword("12345678!")
        assertFalse(missingLetter.hasLetter)
        assertFalse(missingLetter.isValid)
    }
}
