package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SecurityEventType
import com.example.data.SecurityLogEntity
import com.example.data.VaultDatabase
import com.example.data.VaultProfileEntity
import com.example.data.VaultRepository
import com.example.security.BiometricAuthHelper
import com.example.security.BiometricAvailability
import com.example.security.CooldownState
import com.example.security.PrimaryLockType
import com.example.security.QrMatrix
import com.example.security.QrMatrixGenerator
import com.example.security.RestrictedSessionState
import com.example.security.TotpGenerator
import com.example.security.VaultCryptoStore
import com.example.service.VaultServiceBus
import com.example.service.VaultServiceEvent
import com.example.service.VaultWatchdogService
import com.example.system.InstalledAppInfo
import com.example.system.PermissionHelper
import com.example.system.PermissionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class AuthAttemptResult {
    data object Success : AuthAttemptResult()
    data class Failed(val remainingBeforeCooldown: Int, val cooldownSeconds: Int) : AuthAttemptResult()
    data class LockedOut(val remainingSeconds: Int) : AuthAttemptResult()
}

data class VaultUiState(
    val isSetupCompleted: Boolean = false,
    val isLoadingApps: Boolean = true,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val profiles: List<VaultProfileEntity> = emptyList(),
    val selectedProfileId: Long = -1L,
    val selectedDurationMinutes: Int = 60,
    val sessionState: RestrictedSessionState = RestrictedSessionState(),
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    val biometricEnabled: Boolean = false,
    val primaryLockType: PrimaryLockType = PrimaryLockType.PIN,
    val pinLength: Int = 6,
    val totpVerified: Boolean = false,
    val totpSecretBase32: String = "",
    val totpQrMatrix: QrMatrix? = null,
    val cooldownState: CooldownState = CooldownState(),
    val securityLogs: List<SecurityLogEntity> = emptyList(),
    val showRestoreLauncherPrompt: Boolean = false,
    val requestOpenUnlock: Boolean = false,
    val statusBannerMessage: String? = null
) {
    val selectedProfile: VaultProfileEntity?
        get() = profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()

    val whitelistedInstalledApps: List<InstalledAppInfo>
        get() {
            val allowed = sessionState.allowedPackages
            return installedApps.filter { it.packageName in allowed }
        }
}

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = VaultRepository(
        context = appContext,
        dao = VaultDatabase.getInstance(appContext).vaultDao(),
        cryptoStore = VaultCryptoStore(appContext)
    )

    private val _uiState = MutableStateFlow(loadInitialSnapshot())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    init {
        observeDatabase()
        observeServiceEvents()
        loadAppsAndSeed()
        ensureTotpQrPrepared()
    }

    private fun loadInitialSnapshot(): VaultUiState {
        val session = repository.getSessionState()
        val now = System.currentTimeMillis()
        val effectiveSession = if (session.isRestrictedActive && session.sessionExpiresAtMs > 0L && now >= session.sessionExpiresAtMs) {
            repository.deactivateRestrictedSession()
        } else {
            session
        }
        val secret = repository.getOrCreateTotpSecret()
        return VaultUiState(
            isSetupCompleted = repository.isSetupCompleted(),
            selectedProfileId = effectiveSession.activeProfileId,
            selectedDurationMinutes = effectiveSession.selectedDurationMinutes,
            sessionState = effectiveSession,
            permissionStatus = PermissionHelper.inspect(appContext),
            biometricAvailability = BiometricAuthHelper.checkAvailability(appContext),
            biometricEnabled = repository.isBiometricEnabled(),
            primaryLockType = repository.getPrimaryLockType(),
            pinLength = repository.getPinLength(),
            totpVerified = repository.isTotpVerified(),
            totpSecretBase32 = secret,
            cooldownState = repository.getCooldownState()
        )
    }

    private fun observeDatabase() {
        viewModelScope.launch {
            combine(repository.profiles, repository.securityLogs) { profiles, logs ->
                profiles to logs
            }.collect { (profiles, logs) ->
                _uiState.update { state ->
                    val validSelectedId = if (profiles.any { it.id == state.selectedProfileId }) {
                        state.selectedProfileId
                    } else {
                        profiles.firstOrNull()?.id ?: -1L
                    }
                    state.copy(
                        profiles = profiles,
                        selectedProfileId = validSelectedId,
                        securityLogs = logs
                    )
                }
            }
        }
    }

    private fun observeServiceEvents() {
        viewModelScope.launch {
            VaultServiceBus.events.collect { event ->
                when (event) {
                    is VaultServiceEvent.SessionAutoExpired -> {
                        val updated = repository.getSessionState()
                        _uiState.update {
                            it.copy(
                                sessionState = updated,
                                requestOpenUnlock = false,
                                statusBannerMessage = "Mode Terbatas berakhir otomatis sesuai batas waktu."
                            )
                        }
                    }
                    is VaultServiceEvent.RequestOwnerUnlock -> {
                        _uiState.update { it.copy(requestOpenUnlock = true) }
                    }
                    is VaultServiceEvent.AppBlocked -> {
                        // Room Flow automatically refreshes securityLogs
                    }
                }
            }
        }
    }

    private fun loadAppsAndSeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = repository.loadInstalledApps()
            repository.ensureDefaultPresetsSeeded(apps)
            val refreshedSession = repository.getSessionState()
            _uiState.update {
                it.copy(
                    installedApps = apps,
                    isLoadingApps = false,
                    selectedProfileId = if (it.selectedProfileId <= 0L) refreshedSession.activeProfileId else it.selectedProfileId
                )
            }
        }
    }

    private fun ensureTotpQrPrepared() {
        viewModelScope.launch(Dispatchers.Default) {
            val secret = _uiState.value.totpSecretBase32.ifBlank { repository.getOrCreateTotpSecret() }
            val uri = TotpGenerator.buildOtpAuthUri(secret)
            val qr = QrMatrixGenerator.generate(uri)
            _uiState.update { it.copy(totpSecretBase32 = secret, totpQrMatrix = qr) }
        }
    }

    fun refreshSystemStatus() {
        val perms = PermissionHelper.inspect(appContext)
        val bio = BiometricAuthHelper.checkAvailability(appContext)
        val session = repository.getSessionState()
        val now = System.currentTimeMillis()
        val activeSession = if (session.isRestrictedActive && session.sessionExpiresAtMs > 0L && now >= session.sessionExpiresAtMs) {
            VaultWatchdogService.stop(appContext)
            repository.deactivateRestrictedSession()
        } else {
            session
        }
        _uiState.update {
            it.copy(
                permissionStatus = perms,
                biometricAvailability = bio,
                sessionState = activeSession,
                cooldownState = repository.getCooldownState()
            )
        }
    }

    fun reloadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = repository.loadInstalledApps()
            _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    // --- Onboarding & Credentials ---

    fun savePrimaryCredential(secret: String, lockType: PrimaryLockType) {
        repository.savePrimaryCredential(secret, lockType)
        _uiState.update {
            it.copy(
                primaryLockType = lockType,
                pinLength = if (lockType == PrimaryLockType.PIN) secret.length else 0
            )
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        repository.setBiometricEnabled(enabled)
        _uiState.update { it.copy(biometricEnabled = enabled) }
    }

    fun verifyAndSealTotp(code: String): Boolean {
        val valid = repository.verifyTotpCode(code)
        if (valid) {
            repository.setTotpVerified(true)
            _uiState.update {
                it.copy(
                    totpVerified = true,
                    totpQrMatrix = null // Sealed & hidden once verified per PRD Section 4.2
                )
            }
        }
        return valid
    }

    fun regenerateTotpKey() {
        viewModelScope.launch {
            val newSecret = repository.regenerateTotpSecret()
            val qr = withContext(Dispatchers.Default) {
                QrMatrixGenerator.generate(TotpGenerator.buildOtpAuthUri(newSecret))
            }
            _uiState.update {
                it.copy(
                    totpSecretBase32 = newSecret,
                    totpVerified = false,
                    totpQrMatrix = qr
                )
            }
        }
    }

    fun completeOnboarding() {
        repository.setSetupCompleted(true)
        _uiState.update { it.copy(isSetupCompleted = true) }
    }

    // --- Profiles & Whitelist ---

    fun selectProfile(profileId: Long) {
        repository.saveActiveProfileId(profileId)
        val matched = _uiState.value.profiles.firstOrNull { it.id == profileId }
        val duration = matched?.defaultDurationMinutes ?: _uiState.value.selectedDurationMinutes
        repository.saveSelectedDuration(duration)
        _uiState.update {
            it.copy(
                selectedProfileId = profileId,
                selectedDurationMinutes = duration
            )
        }
    }

    fun selectDuration(minutes: Int) {
        repository.saveSelectedDuration(minutes)
        _uiState.update { it.copy(selectedDurationMinutes = minutes) }
    }

    fun toggleAppInSelectedProfile(packageName: String) {
        val profile = _uiState.value.selectedProfile ?: return
        val current = profile.allowedPackageSet().toMutableSet()
        if (!current.add(packageName)) {
            current.remove(packageName)
        }
        viewModelScope.launch {
            repository.updateProfilePackages(profile, current)
        }
    }

    fun createCustomProfile(
        name: String,
        description: String,
        iconKey: String,
        durationMinutes: Int,
        allowedPackages: Set<String>
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createProfile(
                name = name,
                description = description,
                iconKey = iconKey,
                allowedPackages = allowedPackages,
                defaultDurationMinutes = durationMinutes
            )
            repository.saveActiveProfileId(newId)
            repository.saveSelectedDuration(durationMinutes)
            _uiState.update {
                it.copy(
                    selectedProfileId = newId,
                    selectedDurationMinutes = durationMinutes
                )
            }
        }
    }

    fun updateCustomProfile(
        profile: VaultProfileEntity,
        name: String,
        description: String,
        iconKey: String,
        durationMinutes: Int,
        allowedPackages: Set<String>
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val updated = profile.copy(
                name = name.trim(),
                description = description.trim().ifBlank { profile.description },
                iconKey = iconKey,
                defaultDurationMinutes = durationMinutes,
                allowedPackagesCsv = allowedPackages.joinToString(",")
            )
            repository.updateProfile(updated)
            if (_uiState.value.selectedProfileId == profile.id) {
                repository.saveSelectedDuration(durationMinutes)
                _uiState.update { it.copy(selectedDurationMinutes = durationMinutes) }
            }
        }
    }

    fun deleteCustomProfile(profileId: Long) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
        }
    }

    // --- Restricted Mode Activation & Exit ---

    fun activateRestrictedMode() {
        val state = _uiState.value
        val profile = state.selectedProfile ?: return
        val allowed = profile.allowedPackageSet()
        val duration = state.selectedDurationMinutes

        val session = repository.activateRestrictedSession(
            profileId = profile.id,
            profileName = profile.name,
            allowedPackages = allowed,
            durationMinutes = duration
        )

        VaultWatchdogService.start(appContext)

        viewModelScope.launch {
            val durationDesc = if (duration > 0) "$duration menit" else "tanpa batas waktu"
            repository.logEvent(
                eventType = SecurityEventType.ACTIVATED,
                title = "Mode Terbatas Diaktifkan",
                detail = "Profil \"${profile.name}\" aktif (${allowed.size} aplikasi diizinkan, durasi $durationDesc)."
            )
        }

        _uiState.update {
            it.copy(
                sessionState = session,
                showRestoreLauncherPrompt = false,
                requestOpenUnlock = false
            )
        }
    }

    fun verifyPrimaryUnlock(input: String): AuthAttemptResult {
        val currentCooldown = repository.getCooldownState()
        if (currentCooldown.isLockedOut()) {
            _uiState.update { it.copy(cooldownState = currentCooldown) }
            return AuthAttemptResult.LockedOut(currentCooldown.remainingSeconds())
        }

        return if (repository.verifyPrimaryCredential(input)) {
            repository.resetFailedAttempts()
            _uiState.update { it.copy(cooldownState = CooldownState()) }
            AuthAttemptResult.Success
        } else {
            val next = repository.recordFailedAttempt()
            _uiState.update { it.copy(cooldownState = next) }
            viewModelScope.launch {
                repository.logEvent(
                    eventType = SecurityEventType.AUTH_FAILED,
                    title = "Percobaan Kunci Gagal",
                    detail = "Verifikasi PIN/Pola tidak cocok (percobaan ke-${next.failedAttempts})."
                )
            }
            val remainingBeforeLock = (VaultCryptoStore.MAX_ATTEMPTS_BEFORE_COOLDOWN - next.failedAttempts).coerceAtLeast(0)
            AuthAttemptResult.Failed(remainingBeforeLock, next.remainingSeconds())
        }
    }

    fun verifyTotpUnlock(code: String): AuthAttemptResult {
        val currentCooldown = repository.getCooldownState()
        if (currentCooldown.isLockedOut()) {
            _uiState.update { it.copy(cooldownState = currentCooldown) }
            return AuthAttemptResult.LockedOut(currentCooldown.remainingSeconds())
        }

        return if (repository.verifyTotpCode(code)) {
            repository.resetFailedAttempts()
            _uiState.update { it.copy(cooldownState = CooldownState()) }
            AuthAttemptResult.Success
        } else {
            val next = repository.recordFailedAttempt()
            _uiState.update { it.copy(cooldownState = next) }
            viewModelScope.launch {
                repository.logEvent(
                    eventType = SecurityEventType.AUTH_FAILED,
                    title = "Kode TOTP Tidak Valid",
                    detail = "Kode darurat 6 digit ditolak (percobaan ke-${next.failedAttempts})."
                )
            }
            val remainingBeforeLock = (VaultCryptoStore.MAX_ATTEMPTS_BEFORE_COOLDOWN - next.failedAttempts).coerceAtLeast(0)
            AuthAttemptResult.Failed(remainingBeforeLock, next.remainingSeconds())
        }
    }

    fun deactivateRestrictedMode(methodLabel: String) {
        val activeName = _uiState.value.sessionState.activeProfileName
        VaultWatchdogService.stop(appContext)
        val session = repository.deactivateRestrictedSession()
        val perms = PermissionHelper.inspect(appContext)

        viewModelScope.launch {
            repository.logEvent(
                eventType = SecurityEventType.DEACTIVATED,
                title = "Mode Terbatas Dinonaktifkan",
                detail = "Sesi \"$activeName\" dibuka pemilik melalui $methodLabel."
            )
        }

        _uiState.update {
            it.copy(
                sessionState = session,
                permissionStatus = perms,
                requestOpenUnlock = false,
                showRestoreLauncherPrompt = perms.isDefaultLauncher
            )
        }
    }

    fun dismissRestoreLauncherPrompt() {
        _uiState.update { it.copy(showRestoreLauncherPrompt = false) }
    }

    fun consumeOpenUnlockRequest() {
        _uiState.update { it.copy(requestOpenUnlock = false) }
    }

    fun triggerUnlockFromIntent() {
        if (_uiState.value.sessionState.isRestrictedActive) {
            _uiState.update { it.copy(requestOpenUnlock = true) }
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun clearSecurityLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }
}
