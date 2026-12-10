package com.example.my_kmp_project.feature.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 密码策略与 Go `usecase.ValidatePassword` 对齐的回归测试（P0）。
 *
 * 规则：≥10 字符、≤72 字节、至少字母 + 数字或符号、非弱口令。
 */
class AuthPasswordPolicyTest {

    @Test
    fun too_short_is_rejected() {
        assertEquals("密码至少 10 位", AuthValidators.passwordError("Abc123456"))
        assertFalse(AuthValidators.validatePassword("Abc123456"))
    }

    @Test
    fun minimum_valid_password_passes() {
        assertNull(AuthValidators.passwordError("Abcdef1234"))
        assertTrue(AuthValidators.validatePassword("Abcdef1234"))
    }

    @Test
    fun symbol_counts_as_non_letter() {
        assertNull(AuthValidators.passwordError("Abcdefgh!@"))
    }

    @Test
    fun letters_only_is_rejected() {
        assertEquals("密码需包含字母和数字或符号", AuthValidators.passwordError("abcdefghij"))
    }

    @Test
    fun digits_only_is_rejected() {
        assertEquals("密码需包含字母和数字或符号", AuthValidators.passwordError("1234567890"))
    }

    @Test
    fun weak_passwords_are_rejected() {
        assertEquals("密码过于简单，请更换", AuthValidators.passwordError("password123"))
        assertEquals("密码过于简单，请更换", AuthValidators.passwordError("aa123456789"))
    }

    @Test
    fun over_72_bytes_is_rejected() {
        val tooLong = "a1".repeat(40) // 80 chars / 80 bytes
        assertNotNull(AuthValidators.passwordError(tooLong))
        assertFalse(AuthValidators.validatePassword(tooLong))
    }

    @Test
    fun email_and_otp_validators_unchanged() {
        assertTrue(AuthValidators.isValidEmail("user@example.com"))
        assertFalse(AuthValidators.isValidEmail("user@"))
        assertTrue(AuthValidators.isValidOtp("123456"))
        assertFalse(AuthValidators.isValidOtp("12345"))
    }
}
