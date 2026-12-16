package com.example.security

import java.net.URLEncoder
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

/**
 * RFC 6238 Time-based One-Time Password (TOTP) engine using HMAC-SHA1,
 * 6 digits, 30-second time step, and Base32 secret encoding.
 */
object TotpGenerator {
    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    const val PERIOD_SECONDS = 30L
    const val DIGITS = 6

    fun generateSecretBase32(byteLength: Int = 20): String {
        val randomBytes = ByteArray(byteLength)
        SecureRandom().nextBytes(randomBytes)
        return encodeBase32(randomBytes)
    }

    fun formatSecretForDisplay(secret: String): String {
        return secret.uppercase().replace(" ", "").chunked(4).joinToString(" ")
    }

    fun buildOtpAuthUri(
        secretBase32: String,
        accountName: String = "Pemilik",
        issuer: String = "VaultMode"
    ): String {
        val encodedIssuer = URLEncoder.encode(issuer, "UTF-8").replace("+", "%20")
        val encodedAccount = URLEncoder.encode(accountName, "UTF-8").replace("+", "%20")
        val cleanSecret = secretBase32.uppercase().replace(" ", "")
        return "otpauth://totp/$encodedIssuer:$encodedAccount" +
            "?secret=$cleanSecret&issuer=$encodedIssuer&algorithm=SHA1&digits=$DIGITS&period=$PERIOD_SECONDS"
    }

    fun generateCode(
        secretBase32: String,
        timeMillis: Long = System.currentTimeMillis()
    ): String {
        val counter = (timeMillis / 1000L) / PERIOD_SECONDS
        return generateCodeForCounter(secretBase32, counter)
    }

    /**
     * Verifies a 6-digit TOTP code with ±1 time step (±30 seconds) tolerance
     * using constant-time byte comparison to prevent timing leaks.
     */
    fun verifyCode(
        secretBase32: String,
        inputCode: String,
        timeMillis: Long = System.currentTimeMillis(),
        windowSteps: Int = 1
    ): Boolean {
        val sanitized = inputCode.trim()
        if (sanitized.length != DIGITS || !sanitized.all { it.isDigit() }) return false
        val currentCounter = (timeMillis / 1000L) / PERIOD_SECONDS
        val inputBytes = sanitized.toByteArray(Charsets.UTF_8)

        var matched = false
        for (offset in -windowSteps..windowSteps) {
            val expected = generateCodeForCounter(secretBase32, currentCounter + offset)
            if (MessageDigest.isEqual(expected.toByteArray(Charsets.UTF_8), inputBytes)) {
                matched = true
            }
        }
        return matched
    }

    fun remainingSecondsInStep(timeMillis: Long = System.currentTimeMillis()): Int {
        val elapsed = ((timeMillis / 1000L) % PERIOD_SECONDS).toInt()
        return (PERIOD_SECONDS.toInt() - elapsed).coerceIn(1, PERIOD_SECONDS.toInt())
    }

    fun stepProgress(timeMillis: Long = System.currentTimeMillis()): Float {
        val msInPeriod = (PERIOD_SECONDS * 1000L).toFloat()
        val elapsedMs = (timeMillis % (PERIOD_SECONDS * 1000L)).toFloat()
        return 1f - (elapsedMs / msInPeriod)
    }

    private fun generateCodeForCounter(secretBase32: String, counter: Long): String {
        val keyBytes = decodeBase32(secretBase32)
        val data = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA1"))
        val hash = mac.doFinal(data)

        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)

        val modulus = 10.0.pow(DIGITS.toDouble()).toInt()
        val otp = binary % modulus
        return otp.toString().padStart(DIGITS, '0')
    }

    fun encodeBase32(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val result = StringBuilder((bytes.size * 8 + 4) / 5)
        var buffer = 0
        var bitsLeft = 0
        for (b in bytes) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                val index = (buffer shr (bitsLeft - 5)) and 0x1F
                bitsLeft -= 5
                result.append(BASE32_ALPHABET[index])
            }
        }
        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1F
            result.append(BASE32_ALPHABET[index])
        }
        return result.toString()
    }

    fun decodeBase32(input: String): ByteArray {
        val cleaned = input.uppercase().replace("=", "").replace(" ", "").replace("-", "")
        val out = ByteArray((cleaned.length * 5) / 8)
        var buffer = 0
        var bitsLeft = 0
        var outIndex = 0
        for (ch in cleaned) {
            val value = BASE32_ALPHABET.indexOf(ch)
            if (value < 0) continue
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8 && outIndex < out.size) {
                bitsLeft -= 8
                out[outIndex++] = ((buffer shr bitsLeft) and 0xFF).toByte()
            }
        }
        return out.copyOf(outIndex)
    }
}
