package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import kotlin.math.min
import kotlin.math.pow

enum class PrimaryLockType {
    PIN,
    PATTERN
}

data class RestrictedSessionState(
    val isRestrictedActive: Boolean = false,
    val activeProfileId: Long = -1L,
    val activeProfileName: String = "",
    val allowedPackages: Set<String> = emptySet(),
    val sessionStartMs: Long = 0L,
    val sessionExpiresAtMs: Long = 0L, // 0 = unlimited
    val selectedDurationMinutes: Int = 60
)

data class CooldownState(
    val failedAttempts: Int = 0,
    val cooldownUntilMs: Long = 0L
) {
    fun remainingSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        val diff = cooldownUntilMs - nowMs
        return if (diff > 0L) ((diff + 999L) / 1000L).toInt() else 0
    }

    fun isLockedOut(nowMs: Long = System.currentTimeMillis()): Boolean = cooldownUntilMs > nowMs
}

/**
 * Local zero-cloud cryptographic store backed by Android Keystore (AES-256-GCM)
 * and PBKDF2WithHmacSHA256 for primary PIN/Pattern verification.
 */
class VaultCryptoStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isSetupCompleted(): Boolean = prefs.getBoolean(KEY_SETUP_COMPLETED, false)

    fun setSetupCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_SETUP_COMPLETED, completed).apply()
    }

    fun getPrimaryLockType(): PrimaryLockType {
        val raw = prefs.getString(KEY_LOCK_TYPE, PrimaryLockType.PIN.name)
        return runCatching { PrimaryLockType.valueOf(raw ?: PrimaryLockType.PIN.name) }
            .getOrDefault(PrimaryLockType.PIN)
    }

    fun getPinLength(): Int = prefs.getInt(KEY_PIN_LENGTH, 6)

    fun hasPrimaryCredential(): Boolean = !prefs.getString(KEY_CREDENTIAL_HASH, null).isNullOrBlank()

    fun savePrimaryCredential(secret: String, lockType: PrimaryLockType) {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = derivePbkdf2(secret, salt)
        prefs.edit()
            .putString(KEY_LOCK_TYPE, lockType.name)
            .putInt(KEY_PIN_LENGTH, if (lockType == PrimaryLockType.PIN) secret.length else 0)
            .putString(KEY_CREDENTIAL_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_CREDENTIAL_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    fun verifyPrimaryCredential(input: String): Boolean {
        val saltStr = prefs.getString(KEY_CREDENTIAL_SALT, null) ?: return false
        val hashStr = prefs.getString(KEY_CREDENTIAL_HASH, null) ?: return false
        val salt = Base64.decode(saltStr, Base64.NO_WRAP)
        val expectedHash = Base64.decode(hashStr, Base64.NO_WRAP)
        val candidateHash = derivePbkdf2(input, salt)
        return MessageDigest.isEqual(expectedHash, candidateHash)
    }

    fun isBiometricEnabled(): Boolean = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun isTotpVerified(): Boolean = prefs.getBoolean(KEY_TOTP_VERIFIED, false)

    fun setTotpVerified(verified: Boolean) {
        prefs.edit().putBoolean(KEY_TOTP_VERIFIED, verified).apply()
    }

    fun getOrCreateTotpSecret(): String {
        val existing = getDecryptedString(KEY_TOTP_SECRET_ENC)
        if (!existing.isNullOrBlank()) return existing
        val generated = TotpGenerator.generateSecretBase32()
        saveEncryptedString(KEY_TOTP_SECRET_ENC, generated)
        return generated
    }

    fun regenerateTotpSecret(): String {
        val generated = TotpGenerator.generateSecretBase32()
        saveEncryptedString(KEY_TOTP_SECRET_ENC, generated)
        setTotpVerified(false)
        return generated
    }

    fun verifyTotpCode(code: String): Boolean {
        val secret = getDecryptedString(KEY_TOTP_SECRET_ENC) ?: return false
        return TotpGenerator.verifyCode(secret, code)
    }

    // --- Anti Brute-Force Cooldown ---

    fun getCooldownState(): CooldownState {
        return CooldownState(
            failedAttempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0),
            cooldownUntilMs = prefs.getLong(KEY_COOLDOWN_UNTIL_MS, 0L)
        )
    }

    fun recordFailedAttempt(nowMs: Long = System.currentTimeMillis()): CooldownState {
        val nextAttempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val cooldownMs = if (nextAttempts >= MAX_ATTEMPTS_BEFORE_COOLDOWN) {
            val exponent = (nextAttempts - MAX_ATTEMPTS_BEFORE_COOLDOWN).toDouble()
            val seconds = min(30.0 * 2.0.pow(exponent), 900.0).toLong()
            nowMs + seconds * 1000L
        } else {
            0L
        }
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, nextAttempts)
            .putLong(KEY_COOLDOWN_UNTIL_MS, cooldownMs)
            .apply()
        return CooldownState(nextAttempts, cooldownMs)
    }

    fun resetFailedAttempts() {
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_COOLDOWN_UNTIL_MS, 0L)
            .apply()
    }

    // --- Persistent Restricted Session State (survives reboot) ---

    fun getSessionState(): RestrictedSessionState {
        val rawPackages = prefs.getStringSet(KEY_ALLOWED_PACKAGES, emptySet()) ?: emptySet()
        return RestrictedSessionState(
            isRestrictedActive = prefs.getBoolean(KEY_RESTRICTED_ACTIVE, false),
            activeProfileId = prefs.getLong(KEY_ACTIVE_PROFILE_ID, -1L),
            activeProfileName = prefs.getString(KEY_ACTIVE_PROFILE_NAME, "") ?: "",
            allowedPackages = rawPackages.toSet(),
            sessionStartMs = prefs.getLong(KEY_SESSION_START_MS, 0L),
            sessionExpiresAtMs = prefs.getLong(KEY_SESSION_EXPIRES_MS, 0L),
            selectedDurationMinutes = prefs.getInt(KEY_SELECTED_DURATION_MIN, 60)
        )
    }

    fun saveSelectedDuration(minutes: Int) {
        prefs.edit().putInt(KEY_SELECTED_DURATION_MIN, minutes).apply()
    }

    fun saveActiveProfileId(profileId: Long) {
        prefs.edit().putLong(KEY_ACTIVE_PROFILE_ID, profileId).apply()
    }

    fun activateRestrictedSession(
        profileId: Long,
        profileName: String,
        allowedPackages: Set<String>,
        durationMinutes: Int,
        nowMs: Long = System.currentTimeMillis()
    ): RestrictedSessionState {
        val expiresAt = if (durationMinutes > 0) nowMs + durationMinutes * 60_000L else 0L
        prefs.edit()
            .putBoolean(KEY_RESTRICTED_ACTIVE, true)
            .putLong(KEY_ACTIVE_PROFILE_ID, profileId)
            .putString(KEY_ACTIVE_PROFILE_NAME, profileName)
            .putStringSet(KEY_ALLOWED_PACKAGES, allowedPackages.toSet())
            .putLong(KEY_SESSION_START_MS, nowMs)
            .putLong(KEY_SESSION_EXPIRES_MS, expiresAt)
            .putInt(KEY_SELECTED_DURATION_MIN, durationMinutes)
            .commit()
        return getSessionState()
    }

    fun deactivateRestrictedSession(): RestrictedSessionState {
        prefs.edit()
            .putBoolean(KEY_RESTRICTED_ACTIVE, false)
            .putLong(KEY_SESSION_START_MS, 0L)
            .putLong(KEY_SESSION_EXPIRES_MS, 0L)
            .commit()
        return getSessionState()
    }

    fun isPresetsSeeded(): Boolean = prefs.getBoolean(KEY_PRESETS_SEEDED, false)

    fun setPresetsSeeded() {
        prefs.edit().putBoolean(KEY_PRESETS_SEEDED, true).apply()
    }

    // --- Keystore AES-256-GCM Helpers ---

    private fun derivePbkdf2(secret: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun getOrCreateKeystoreKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Exception) {
            null
        }
    }

    private fun saveEncryptedString(key: String, plainText: String) {
        val secretKey = getOrCreateKeystoreKey()
        if (secretKey != null) {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            prefs.edit()
                .putString(key, "GCM:" + Base64.encodeToString(combined, Base64.NO_WRAP))
                .apply()
        } else {
            // Safe fallback for Robolectric JVM test environments where AndroidKeyStore is absent
            val encoded = Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            prefs.edit().putString(key, "RAW:$encoded").apply()
        }
    }

    private fun getDecryptedString(key: String): String? {
        val stored = prefs.getString(key, null) ?: return null
        return try {
            when {
                stored.startsWith("GCM:") -> {
                    val secretKey = getOrCreateKeystoreKey() ?: return null
                    val combined = Base64.decode(stored.removePrefix("GCM:"), Base64.NO_WRAP)
                    val ivLen = combined[0].toInt() and 0xFF
                    val iv = combined.copyOfRange(1, 1 + ivLen)
                    val cipherText = combined.copyOfRange(1 + ivLen, combined.size)
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                    String(cipher.doFinal(cipherText), Charsets.UTF_8)
                }
                stored.startsWith("RAW:") -> {
                    String(Base64.decode(stored.removePrefix("RAW:"), Base64.NO_WRAP), Charsets.UTF_8)
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "vaultmode_secure_store"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "vaultmode_master_aes_key"
        private const val PBKDF2_ITERATIONS = 100_000
        private const val PBKDF2_KEY_BITS = 256
        private const val SALT_BYTES = 16
        const val MAX_ATTEMPTS_BEFORE_COOLDOWN = 3

        private const val KEY_SETUP_COMPLETED = "setup_completed"
        private const val KEY_LOCK_TYPE = "primary_lock_type"
        private const val KEY_PIN_LENGTH = "pin_length"
        private const val KEY_CREDENTIAL_SALT = "credential_salt"
        private const val KEY_CREDENTIAL_HASH = "credential_hash"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_TOTP_VERIFIED = "totp_verified"
        private const val KEY_TOTP_SECRET_ENC = "totp_secret_enc"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_COOLDOWN_UNTIL_MS = "cooldown_until_ms"

        private const val KEY_RESTRICTED_ACTIVE = "is_restricted_active"
        private const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
        private const val KEY_ACTIVE_PROFILE_NAME = "active_profile_name"
        private const val KEY_ALLOWED_PACKAGES = "allowed_packages"
        private const val KEY_SESSION_START_MS = "session_start_ms"
        private const val KEY_SESSION_EXPIRES_MS = "session_expires_ms"
        private const val KEY_SELECTED_DURATION_MIN = "selected_duration_min"
        private const val KEY_PRESETS_SEEDED = "presets_seeded"
    }
}
