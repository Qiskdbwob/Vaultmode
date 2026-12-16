package com.example.data

import android.content.Context
import com.example.security.CooldownState
import com.example.security.PrimaryLockType
import com.example.security.RestrictedSessionState
import com.example.security.VaultCryptoStore
import com.example.system.InstalledAppInfo
import com.example.system.InstalledAppsProvider
import kotlinx.coroutines.flow.Flow

class VaultRepository(
    private val context: Context,
    private val dao: VaultDao,
    val cryptoStore: VaultCryptoStore
) {
    val profiles: Flow<List<VaultProfileEntity>> = dao.observeProfiles()
    val securityLogs: Flow<List<SecurityLogEntity>> = dao.observeSecurityLogs()

    suspend fun loadInstalledApps(): List<InstalledAppInfo> {
        return InstalledAppsProvider.loadLaunchableApps(context)
    }

    suspend fun ensureDefaultPresetsSeeded(installedApps: List<InstalledAppInfo>) {
        if (cryptoStore.isPresetsSeeded() && dao.getProfileCount() > 0) return

        val safeApps = installedApps.filter { !it.isSensitive }
        val videoKeywords = listOf("youtube", "netflix", "video", "media", "spotify", "music", "tiktok", "disney", "vidio")
        val gameKeywords = listOf("game", "mobile.legends", "pubg", "freefire", "roblox", "genshin", "minecraft", "clash")
        val kidsKeywords = listOf("youtube", "kids", "camera", "calc", "clock", "paint", "draw", "music")

        val videoPkgs = safeApps.filter { app ->
            videoKeywords.any { kw ->
                app.packageName.contains(kw, ignoreCase = true) || app.label.contains(kw, ignoreCase = true)
            }
        }.map { it.packageName }.ifEmpty { safeApps.take(2).map { it.packageName } }

        val gamePkgs = safeApps.filter { app ->
            gameKeywords.any { kw ->
                app.packageName.contains(kw, ignoreCase = true) || app.label.contains(kw, ignoreCase = true)
            }
        }.map { it.packageName }.ifEmpty { safeApps.take(3).map { it.packageName } }

        val kidsPkgs = safeApps.filter { app ->
            kidsKeywords.any { kw ->
                app.packageName.contains(kw, ignoreCase = true) || app.label.contains(kw, ignoreCase = true)
            }
        }.map { it.packageName }.ifEmpty { safeApps.take(2).map { it.packageName } }

        val gamingId = dao.insertProfile(
            VaultProfileEntity(
                name = "Mode Gaming",
                description = "Khusus game pilihan tanpa akses pesan atau galeri.",
                iconKey = "gaming",
                allowedPackagesCsv = gamePkgs.joinToString(","),
                defaultDurationMinutes = 60,
                isPreset = true
            )
        )
        dao.insertProfile(
            VaultProfileEntity(
                name = "Mode Nonton",
                description = "Akses pemutar video & hiburan secara aman.",
                iconKey = "video",
                allowedPackagesCsv = videoPkgs.joinToString(","),
                defaultDurationMinutes = 60,
                isPreset = true
            )
        )
        dao.insertProfile(
            VaultProfileEntity(
                name = "Mode Anak",
                description = "Ruang ramah anak dengan batas durasi otomatis.",
                iconKey = "kids",
                allowedPackagesCsv = kidsPkgs.joinToString(","),
                defaultDurationMinutes = 30,
                isPreset = true
            )
        )

        if (cryptoStore.getSessionState().activeProfileId <= 0L) {
            cryptoStore.saveActiveProfileId(gamingId)
        }
        cryptoStore.setPresetsSeeded()
    }

    suspend fun createProfile(
        name: String,
        description: String,
        iconKey: String,
        allowedPackages: Set<String>,
        defaultDurationMinutes: Int
    ): Long {
        return dao.insertProfile(
            VaultProfileEntity(
                name = name.trim(),
                description = description.trim().ifBlank { "Profil pembatasan khusus." },
                iconKey = iconKey,
                allowedPackagesCsv = allowedPackages.joinToString(","),
                defaultDurationMinutes = defaultDurationMinutes,
                isPreset = false
            )
        )
    }

    suspend fun updateProfile(profile: VaultProfileEntity) {
        dao.updateProfile(profile)
    }

    suspend fun updateProfilePackages(profile: VaultProfileEntity, packages: Set<String>) {
        dao.updateProfile(profile.copy(allowedPackagesCsv = packages.joinToString(",")))
    }

    suspend fun deleteProfile(profileId: Long) {
        dao.deleteProfileById(profileId)
    }

    suspend fun logEvent(
        eventType: String,
        title: String,
        detail: String,
        packageName: String? = null
    ) {
        dao.insertLog(
            SecurityLogEntity(
                eventType = eventType,
                title = title,
                detail = detail,
                packageName = packageName
            )
        )
    }

    suspend fun clearLogs() {
        dao.clearLogs()
    }

    // Delegated secure store helpers
    fun isSetupCompleted(): Boolean = cryptoStore.isSetupCompleted()
    fun setSetupCompleted(completed: Boolean) = cryptoStore.setSetupCompleted(completed)
    fun getPrimaryLockType(): PrimaryLockType = cryptoStore.getPrimaryLockType()
    fun getPinLength(): Int = cryptoStore.getPinLength()
    fun savePrimaryCredential(secret: String, lockType: PrimaryLockType) =
        cryptoStore.savePrimaryCredential(secret, lockType)
    fun verifyPrimaryCredential(input: String): Boolean = cryptoStore.verifyPrimaryCredential(input)
    fun isBiometricEnabled(): Boolean = cryptoStore.isBiometricEnabled()
    fun setBiometricEnabled(enabled: Boolean) = cryptoStore.setBiometricEnabled(enabled)
    fun isTotpVerified(): Boolean = cryptoStore.isTotpVerified()
    fun setTotpVerified(verified: Boolean) = cryptoStore.setTotpVerified(verified)
    fun getOrCreateTotpSecret(): String = cryptoStore.getOrCreateTotpSecret()
    fun regenerateTotpSecret(): String = cryptoStore.regenerateTotpSecret()
    fun verifyTotpCode(code: String): Boolean = cryptoStore.verifyTotpCode(code)
    fun getCooldownState(): CooldownState = cryptoStore.getCooldownState()
    fun recordFailedAttempt(): CooldownState = cryptoStore.recordFailedAttempt()
    fun resetFailedAttempts() = cryptoStore.resetFailedAttempts()
    fun getSessionState(): RestrictedSessionState = cryptoStore.getSessionState()
    fun saveSelectedDuration(minutes: Int) = cryptoStore.saveSelectedDuration(minutes)
    fun saveActiveProfileId(id: Long) = cryptoStore.saveActiveProfileId(id)

    fun activateRestrictedSession(
        profileId: Long,
        profileName: String,
        allowedPackages: Set<String>,
        durationMinutes: Int
    ): RestrictedSessionState = cryptoStore.activateRestrictedSession(
        profileId = profileId,
        profileName = profileName,
        allowedPackages = allowedPackages,
        durationMinutes = durationMinutes
    )

    fun deactivateRestrictedSession(): RestrictedSessionState =
        cryptoStore.deactivateRestrictedSession()
}
