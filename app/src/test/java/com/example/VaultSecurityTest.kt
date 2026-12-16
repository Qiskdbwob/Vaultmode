package com.example

import com.example.security.TotpGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultSecurityTest {

    @Test
    fun `totp rfc6238 generates valid 6-digit code and verifies within window`() {
        val secret = TotpGenerator.generateSecretBase32()
        val nowMs = 1_700_000_000_000L

        val code = TotpGenerator.generateCode(secret, nowMs)
        assertEquals(6, code.length)
        assertTrue(code.all { it.isDigit() })

        // Same window
        assertTrue(TotpGenerator.verifyCode(secret, code, nowMs))
        // ±30s tolerance window
        assertTrue(TotpGenerator.verifyCode(secret, code, nowMs + 30_000L))
        assertTrue(TotpGenerator.verifyCode(secret, code, nowMs - 30_000L))
        // Outside tolerance (±90s)
        assertFalse(TotpGenerator.verifyCode(secret, code, nowMs + 90_000L))
        // Invalid code
        assertFalse(TotpGenerator.verifyCode(secret, "000000", nowMs + 123_456_789L))
    }

    @Test
    fun `totp uri follows otpauth standard`() {
        val uri = TotpGenerator.buildOtpAuthUri("JBSWY3DPEHPK3PXP")
        assertTrue(uri.startsWith("otpauth://totp/VaultMode:"))
        assertTrue(uri.contains("secret=JBSWY3DPEHPK3PXP"))
        assertTrue(uri.contains("algorithm=SHA1"))
        assertTrue(uri.contains("digits=6"))
        assertTrue(uri.contains("period=30"))
    }
}
