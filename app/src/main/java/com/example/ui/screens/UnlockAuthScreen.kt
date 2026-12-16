package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricAuthHelper
import com.example.security.BiometricAvailability
import com.example.security.PrimaryLockType
import com.example.security.TotpGenerator
import com.example.ui.AuthAttemptResult
import com.example.ui.VaultUiState
import com.example.ui.components.TotpDigitBoxes
import com.example.ui.components.VaultAtmosphereBackground
import com.example.ui.components.VaultGlassCard
import com.example.ui.components.VaultOrbitalShield
import com.example.ui.components.VaultPatternPad
import com.example.ui.components.VaultPinPad
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultBorderGlow
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultRose
import com.example.ui.theme.VaultSlateNavy
import com.example.ui.theme.VaultSurfaceLow
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import kotlinx.coroutines.delay

@Composable
fun UnlockAuthScreen(
    uiState: VaultUiState,
    title: String,
    subtitle: String,
    onVerifyPrimary: (String) -> AuthAttemptResult,
    onVerifyTotp: (String) -> AuthAttemptResult,
    onAuthenticated: (methodLabel: String) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler { onCancel() }

    val context = LocalContext.current
    val activity = context as? FragmentActivity

    var useTotpMode by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var totpInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var errorTrigger by remember { mutableIntStateOf(0) }

    var cooldownSeconds by remember { mutableIntStateOf(uiState.cooldownState.remainingSeconds()) }
    var totpRemainingSecs by remember { mutableIntStateOf(TotpGenerator.remainingSecondsInStep()) }
    var totpProgress by remember { mutableStateOf(TotpGenerator.stepProgress()) }

    LaunchedEffect(uiState.cooldownState.cooldownUntilMs) {
        while (true) {
            val rem = uiState.cooldownState.remainingSeconds()
            cooldownSeconds = rem
            if (rem <= 0) break
            delay(500L)
        }
    }

    LaunchedEffect(useTotpMode) {
        if (useTotpMode) {
            while (true) {
                totpRemainingSecs = TotpGenerator.remainingSecondsInStep()
                totpProgress = TotpGenerator.stepProgress()
                delay(500L)
            }
        }
    }

    val isLockedOut = cooldownSeconds > 0
    val biometricReady = uiState.biometricEnabled &&
        uiState.biometricAvailability == BiometricAvailability.AVAILABLE &&
        activity != null

    fun handleResult(result: AuthAttemptResult, successMethod: String, isTotp: Boolean) {
        when (result) {
            AuthAttemptResult.Success -> {
                errorMessage = null
                onAuthenticated(successMethod)
            }
            is AuthAttemptResult.Failed -> {
                if (isTotp) totpInput = "" else pinInput = ""
                errorTrigger++
                errorMessage = if (result.cooldownSeconds > 0) {
                    "Terlalu banyak percobaan gagal. Terkunci selama ${result.cooldownSeconds} detik."
                } else {
                    val label = if (isTotp) "Kode TOTP" else if (uiState.primaryLockType == PrimaryLockType.PIN) "PIN" else "Pola"
                    "$label tidak cocok. Sisa ${result.remainingBeforeCooldown} percobaan sebelum jeda."
                }
            }
            is AuthAttemptResult.LockedOut -> {
                cooldownSeconds = result.remainingSeconds
                errorTrigger++
                errorMessage = "Input terkunci sementara (${result.remainingSeconds} detik)."
            }
        }
    }

    VaultAtmosphereBackground(isRestrictedAccent = isLockedOut) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Cancel Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("unlock_cancel_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = VaultTextPrimary
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (useTotpMode) "PEMULIHAN TOTP" else "VERIFIKASI PEMILIK",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (useTotpMode) VaultAmber else VaultEmeraldBright
                )
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(6.dp))

            VaultOrbitalShield(
                accentColor = when {
                    isLockedOut -> VaultRose
                    useTotpMode -> VaultAmber
                    else -> VaultEmerald
                },
                isActivePulse = true,
                icon = if (useTotpMode) Icons.Rounded.Key else Icons.Rounded.Lock,
                size = 86.dp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (useTotpMode) "Kode Darurat (TOTP)" else title,
                style = MaterialTheme.typography.headlineMedium,
                color = VaultTextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (useTotpMode) {
                    "Masukkan 6 digit kode dari aplikasi Authenticator di perangkat kedua Anda."
                } else {
                    subtitle
                },
                style = MaterialTheme.typography.bodySmall,
                color = VaultTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Anti Brute-Force Cooldown Banner
            AnimatedVisibility(visible = isLockedOut) {
                VaultGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    borderColor = VaultRose,
                    containerColor = VaultRose.copy(alpha = 0.14f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = VaultRose
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Perlindungan Anti Brute-Force aktif. Tunggu ${cooldownSeconds} detik sebelum mencoba lagi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextPrimary
                        )
                    }
                }
            }

            AnimatedVisibility(visible = errorMessage != null && !isLockedOut) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = VaultRose,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Main Auth Body (Primary PIN/Pattern OR TOTP Emergency Mode)
            AnimatedContent(
                targetState = useTotpMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "unlockAuthMode"
            ) { totpMode ->
                if (totpMode) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TotpDigitBoxes(
                            code = totpInput,
                            isError = errorMessage != null,
                            errorTrigger = errorTrigger
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.widthIn(max = 290.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Toleransi ±30d (RFC 6238)",
                                style = MaterialTheme.typography.bodySmall,
                                color = VaultTextSecondary
                            )
                            Text(
                                text = "${totpRemainingSecs}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = VaultAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { totpProgress },
                            modifier = Modifier
                                .widthIn(max = 290.dp)
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = VaultAmber,
                            trackColor = VaultSlateNavy
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        VaultPinPad(
                            pin = totpInput,
                            maxLength = 6,
                            minLengthToSubmit = 6,
                            showSubmitButton = true,
                            errorTrigger = errorTrigger,
                            enabled = !isLockedOut,
                            onDigitPress = { d ->
                                errorMessage = null
                                if (totpInput.length < 6) {
                                    totpInput += d
                                    if (totpInput.length == 6) {
                                        val res = onVerifyTotp(totpInput)
                                        handleResult(res, "Kode Darurat TOTP", isTotp = true)
                                    }
                                }
                            },
                            onBackspace = {
                                errorMessage = null
                                if (totpInput.isNotEmpty()) totpInput = totpInput.dropLast(1)
                            },
                            onSubmit = {
                                if (totpInput.length == 6) {
                                    val res = onVerifyTotp(totpInput)
                                    handleResult(res, "Kode Darurat TOTP", isTotp = true)
                                }
                            }
                        )
                    }
                } else if (uiState.primaryLockType == PrimaryLockType.PIN) {
                    val expectedLen = uiState.pinLength.coerceIn(4, 6)
                    VaultPinPad(
                        pin = pinInput,
                        maxLength = expectedLen,
                        minLengthToSubmit = expectedLen,
                        showSubmitButton = true,
                        errorTrigger = errorTrigger,
                        enabled = !isLockedOut,
                        onDigitPress = { d ->
                            errorMessage = null
                            if (pinInput.length < expectedLen) {
                                pinInput += d
                                if (pinInput.length == expectedLen) {
                                    val res = onVerifyPrimary(pinInput)
                                    handleResult(res, "PIN Utama", isTotp = false)
                                }
                            }
                        },
                        onBackspace = {
                            errorMessage = null
                            if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                        },
                        onSubmit = {
                            if (pinInput.length >= 4) {
                                val res = onVerifyPrimary(pinInput)
                                handleResult(res, "PIN Utama", isTotp = false)
                            }
                        }
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        VaultPatternPad(
                            enabled = !isLockedOut,
                            isError = errorMessage != null,
                            errorTrigger = errorTrigger,
                            onPatternCompleted = { pattern ->
                                val res = onVerifyPrimary(pattern)
                                handleResult(res, "Pola Utama", isTotp = false)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Recovery Layer 1: Biometric Button (always accessible as offline owner bypass)
            if (biometricReady && !useTotpMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("unlock_biometric_button")
                        .clip(RoundedCornerShape(16.dp))
                        .background(VaultEmerald.copy(alpha = 0.14f))
                        .border(1.dp, VaultEmerald.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable {
                            BiometricAuthHelper.authenticate(
                                activity = activity!!,
                                onSuccess = { onAuthenticated("Biometrik Lokal") },
                                onError = { msg -> errorMessage = msg }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = VaultEmeraldBright
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Gunakan Sidik Jari / Wajah",
                            style = MaterialTheme.typography.labelLarge,
                            color = VaultEmeraldBright
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Recovery Layer 2: Toggle TOTP Emergency Code
            TextButton(
                onClick = {
                    useTotpMode = !useTotpMode
                    pinInput = ""
                    totpInput = ""
                    errorMessage = null
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("toggle_totp_recovery_button")
            ) {
                Icon(
                    imageVector = if (useTotpMode) Icons.Rounded.Lock else Icons.Rounded.Key,
                    contentDescription = null,
                    tint = VaultAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (useTotpMode) {
                        "Kembali ke PIN / Pola Utama"
                    } else {
                        "Gunakan Kode Darurat (TOTP)"
                    },
                    color = VaultAmber
                )
            }
        }
    }
}

@Composable
fun ChangeCredentialScreen(
    onSaveNewCredential: (String, PrimaryLockType) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler { onCancel() }

    var selectedType by remember { mutableStateOf(PrimaryLockType.PIN) }
    var firstEntry by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var errorTrigger by remember { mutableIntStateOf(0) }

    val isConfirming = firstEntry != null

    VaultAtmosphereBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancel) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Batal",
                        tint = VaultTextPrimary
                    )
                }
                Text(
                    text = if (isConfirming) "Konfirmasi Kunci Baru" else "Atur Kunci Utama Baru",
                    style = MaterialTheme.typography.titleLarge,
                    color = VaultTextPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(VaultSurfaceLow)
                    .border(1.dp, VaultBorderGlow, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(PrimaryLockType.PIN to "PIN (4–6 Digit)", PrimaryLockType.PATTERN to "Pola").forEach { (type, label) ->
                    val active = selectedType == type
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) VaultEmerald else VaultSurfaceLow)
                            .clickable {
                                selectedType = type
                                firstEntry = null
                                pin = ""
                                errorMsg = null
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) VaultSlateNavy else VaultTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            AnimatedVisibility(visible = errorMsg != null) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = VaultRose,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (selectedType == PrimaryLockType.PIN) {
                VaultPinPad(
                    pin = pin,
                    maxLength = if (isConfirming) (firstEntry?.length ?: 6) else 6,
                    minLengthToSubmit = 4,
                    showSubmitButton = true,
                    errorTrigger = errorTrigger,
                    onDigitPress = { d ->
                        errorMsg = null
                        val maxL = if (isConfirming) (firstEntry?.length ?: 6) else 6
                        if (pin.length < maxL) pin += d
                    },
                    onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                    onSubmit = {
                        if (pin.length < 4) {
                            errorMsg = "PIN minimal 4 digit."
                            errorTrigger++
                        } else if (!isConfirming) {
                            firstEntry = pin
                            pin = ""
                        } else if (pin == firstEntry) {
                            onSaveNewCredential(pin, PrimaryLockType.PIN)
                        } else {
                            errorMsg = "PIN tidak cocok."
                            pin = ""
                            errorTrigger++
                        }
                    }
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                com.example.ui.components.VaultStatusBadge(
                    label = if (isConfirming) "Langkah 2/2 • Gambar ulang pola untuk konfirmasi" else "Langkah 1/2 • Hubungkan min. 4 titik",
                    color = if (isConfirming) VaultEmeraldBright else VaultTextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                VaultPatternPad(
                    isError = errorMsg != null,
                    errorTrigger = errorTrigger,
                    onPatternCompleted = { pattern ->
                        if (pattern.split("-").size < 4) {
                            errorMsg = "Minimal 4 titik."
                            errorTrigger++
                        } else if (!isConfirming) {
                            firstEntry = pattern
                            errorMsg = null
                        } else if (pattern == firstEntry) {
                            onSaveNewCredential(pattern, PrimaryLockType.PATTERN)
                        } else {
                            errorMsg = "Pola konfirmasi tidak cocok."
                            errorTrigger++
                        }
                    }
                )
                if (isConfirming) {
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(onClick = {
                        firstEntry = null
                        errorMsg = null
                    }) {
                        Text("Ulangi Buat Pola", color = VaultTextSecondary)
                    }
                }
            }
        }
    }
}
