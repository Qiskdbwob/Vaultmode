package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.BiometricAvailability
import com.example.security.PrimaryLockType
import com.example.security.TotpGenerator
import com.example.system.PermissionHelper
import com.example.ui.VaultUiState
import com.example.ui.components.QrCodeCard
import com.example.ui.components.VaultAtmosphereBackground
import com.example.ui.components.VaultGlassCard
import com.example.ui.components.VaultOrbitalShield
import com.example.ui.components.VaultPatternPad
import com.example.ui.components.VaultPinPad
import com.example.ui.components.VaultPrimaryButton
import com.example.ui.components.VaultStatusBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultBorderSubtle
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultRose
import com.example.ui.theme.VaultSlateNavy
import com.example.ui.theme.VaultSurfaceLow
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import kotlinx.coroutines.delay

@Composable
fun OnboardingScreen(
    uiState: VaultUiState,
    onSavePrimaryCredential: (String, PrimaryLockType) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onVerifyTotp: (String) -> Boolean,
    onRefreshPermissions: () -> Unit,
    onCompleteSetup: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 4

    VaultAtmosphereBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar with Back & Animated Step Progress Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Langkah sebelumnya",
                            tint = VaultTextPrimary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalSteps) { index ->
                        val active = index == step
                        val done = index < step
                        val width by animateDpAsState(
                            targetValue = if (active) 28.dp else 10.dp,
                            animationSpec = tween(260),
                            label = "pillWidth$index"
                        )
                        val color by animateColorAsState(
                            targetValue = when {
                                active -> VaultEmeraldBright
                                done -> VaultEmerald.copy(alpha = 0.65f)
                                else -> VaultSlateNavy
                            },
                            animationSpec = tween(260),
                            label = "pillColor$index"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }

                Text(
                    text = "${step + 1}/$totalSteps",
                    style = MaterialTheme.typography.labelSmall,
                    color = VaultTextSecondary,
                    modifier = Modifier.width(48.dp),
                    textAlign = TextAlign.End
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(320)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(260)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(180)))
                },
                label = "onboardingStepTransition"
            ) { currentStep ->
                when (currentStep) {
                    0 -> WelcomeOnboardingStep(onContinue = { step = 1 })
                    1 -> PrimaryLockSetupStep(
                        onCredentialConfirmed = { secret, type ->
                            onSavePrimaryCredential(secret, type)
                            step = 2
                        }
                    )
                    2 -> RecoverySetupStep(
                        uiState = uiState,
                        onSetBiometricEnabled = onSetBiometricEnabled,
                        onVerifyTotp = onVerifyTotp,
                        onContinue = { step = 3 }
                    )
                    3 -> PermissionWizardStep(
                        uiState = uiState,
                        onRefreshPermissions = onRefreshPermissions,
                        onFinish = onCompleteSetup
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeOnboardingStep(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        VaultOrbitalShield(
            accentColor = VaultEmerald,
            isActivePulse = true,
            icon = Icons.Rounded.Shield,
            size = 148.dp
        )
        Spacer(modifier = Modifier.height(22.dp))
        VaultStatusBadge(label = "100% Tanpa Accessibility Service", color = VaultEmeraldBright)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Pinjamkan Ponsel\nTanpa Rasa Cemas",
            style = MaterialTheme.typography.displaySmall,
            color = VaultTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "VaultMode membungkus perangkat dalam mode terbatas 3 lapis dengan pemulihan biometrik & TOTP offline.",
            style = MaterialTheme.typography.bodyMedium,
            color = VaultTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        FeatureHighlightCard(
            icon = Icons.Rounded.Layers,
            accent = VaultEmeraldBright,
            title = "Arsitektur 3 Lapisan Hibrida",
            description = "Custom Launcher Whitelist, Status Bar Shield, dan Watchdog UsageStats 300ms."
        )
        Spacer(modifier = Modifier.height(12.dp))
        FeatureHighlightCard(
            icon = Icons.Rounded.VerifiedUser,
            accent = VaultCyan,
            title = "Pemulihan Biometrik & TOTP Offline",
            description = "Tidak akan terkunci keluar — buka darurat lewat sidik jari atau Authenticator."
        )
        Spacer(modifier = Modifier.height(12.dp))
        FeatureHighlightCard(
            icon = Icons.Rounded.Timer,
            accent = VaultAmber,
            title = "Auto-Expire Anti-Lockout",
            description = "Mode terbatas otomatis berakhir sesuai durasi pilihan Anda."
        )

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(20.dp))

        VaultPrimaryButton(
            text = "Mulai Konfigurasi",
            icon = Icons.AutoMirrored.Rounded.ArrowForward,
            onClick = onContinue,
            testTag = "onboarding_start_button",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun FeatureHighlightCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    description: String
) {
    VaultGlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
        cornerRadius = 18.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = VaultTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
            }
        }
    }
}

@Composable
private fun PrimaryLockSetupStep(
    onCredentialConfirmed: (String, PrimaryLockType) -> Unit
) {
    var selectedType by remember { mutableStateOf(PrimaryLockType.PIN) }
    var firstEntry by remember { mutableStateOf<String?>(null) }
    var currentPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var errorTrigger by remember { mutableIntStateOf(0) }

    val isConfirming = firstEntry != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isConfirming) "Konfirmasi Kunci Utama" else "Buat Kunci Utama",
            style = MaterialTheme.typography.headlineMedium,
            color = VaultTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when {
                selectedType == PrimaryLockType.PIN && !isConfirming ->
                    "Masukkan 4 hingga 6 digit PIN untuk mengunci dan membuka VaultMode."
                selectedType == PrimaryLockType.PIN && isConfirming ->
                    "Masukkan ulang PIN yang sama untuk verifikasi."
                !isConfirming ->
                    "Hubungkan minimal 4 titik pada pola di bawah ini."
                else ->
                    "Gambar ulang pola yang sama untuk mengonfirmasi."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = VaultTextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Segmented toggle PIN vs Pola
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(VaultSurfaceLow)
                .border(1.dp, VaultBorderSubtle, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LockModeChip(
                label = "PIN (4–6 Digit)",
                selected = selectedType == PrimaryLockType.PIN,
                testTag = "setup_mode_pin",
                onClick = {
                    selectedType = PrimaryLockType.PIN
                    firstEntry = null
                    currentPin = ""
                    errorMessage = null
                },
                modifier = Modifier.weight(1f)
            )
            LockModeChip(
                label = "Pola (Pattern)",
                selected = selectedType == PrimaryLockType.PATTERN,
                testTag = "setup_mode_pattern",
                onClick = {
                    selectedType = PrimaryLockType.PATTERN
                    firstEntry = null
                    currentPin = ""
                    errorMessage = null
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedVisibility(visible = errorMessage != null) {
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = VaultRose,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }

        AnimatedContent(
            targetState = selectedType,
            label = "lockTypeInput"
        ) { mode ->
            if (mode == PrimaryLockType.PIN) {
                VaultPinPad(
                    pin = currentPin,
                    maxLength = if (isConfirming) (firstEntry?.length ?: 6) else 6,
                    minLengthToSubmit = 4,
                    showSubmitButton = true,
                    errorTrigger = errorTrigger,
                    onDigitPress = { digit ->
                        errorMessage = null
                        val maxLen = if (isConfirming) (firstEntry?.length ?: 6) else 6
                        if (currentPin.length < maxLen) {
                            currentPin += digit
                        }
                    },
                    onBackspace = {
                        errorMessage = null
                        if (currentPin.isNotEmpty()) currentPin = currentPin.dropLast(1)
                    },
                    onSubmit = {
                        if (currentPin.length < 4) {
                            errorMessage = "PIN minimal 4 digit."
                            errorTrigger++
                        } else if (!isConfirming) {
                            firstEntry = currentPin
                            currentPin = ""
                            errorMessage = null
                        } else if (currentPin == firstEntry) {
                            onCredentialConfirmed(currentPin, PrimaryLockType.PIN)
                        } else {
                            errorMessage = "PIN konfirmasi tidak cocok. Coba lagi."
                            currentPin = ""
                            errorTrigger++
                        }
                    }
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    VaultStatusBadge(
                        label = if (isConfirming) "Langkah 2/2 • Gambar ulang pola untuk konfirmasi" else "Langkah 1/2 • Hubungkan min. 4 titik",
                        color = if (isConfirming) VaultEmeraldBright else VaultTextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    VaultPatternPad(
                        isError = errorMessage != null,
                        errorTrigger = errorTrigger,
                        onPatternCompleted = { pattern ->
                            val nodeCount = pattern.split("-").size
                            if (nodeCount < 4) {
                                errorMessage = "Hubungkan minimal 4 titik."
                                errorTrigger++
                            } else if (!isConfirming) {
                                firstEntry = pattern
                                errorMessage = null
                            } else if (pattern == firstEntry) {
                                onCredentialConfirmed(pattern, PrimaryLockType.PATTERN)
                            } else {
                                errorMessage = "Pola tidak cocok. Silakan gambar ulang."
                                errorTrigger++
                            }
                        }
                    )
                    if (isConfirming) {
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(onClick = {
                            firstEntry = null
                            errorMessage = null
                        }) {
                            Text("Ulangi Buat Pola", color = VaultTextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockModeChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) VaultEmerald else Color.Transparent,
        animationSpec = tween(220),
        label = "chipBg"
    )
    Box(
        modifier = modifier
            .testTag(testTag)
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) VaultObsidian else VaultTextSecondary
        )
    }
}

@Composable
private fun RecoverySetupStep(
    uiState: VaultUiState,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onVerifyTotp: (String) -> Boolean,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var totpCodeInput by remember { mutableStateOf("") }
    var totpError by remember { mutableStateOf<String?>(null) }
    var remainingSecs by remember { mutableIntStateOf(TotpGenerator.remainingSecondsInStep()) }
    var progress by remember { mutableStateOf(TotpGenerator.stepProgress()) }

    LaunchedEffect(Unit) {
        while (true) {
            remainingSecs = TotpGenerator.remainingSecondsInStep()
            progress = TotpGenerator.stepProgress()
            delay(500L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Pemulihan Berlapis",
            style = MaterialTheme.typography.headlineMedium,
            color = VaultTextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Tambahkan biometrik lokal dan kode darurat TOTP offline (RFC 6238) agar Anda tidak pernah terkunci keluar.",
            style = MaterialTheme.typography.bodyMedium,
            color = VaultTextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Layer 1: Biometric Recovery Card
        VaultGlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = if (uiState.biometricEnabled) VaultEmerald.copy(alpha = 0.6f) else VaultBorderSubtle
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(VaultEmerald.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = "Biometrik",
                        tint = VaultEmeraldBright
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sidik Jari / Wajah",
                        style = MaterialTheme.typography.titleMedium,
                        color = VaultTextPrimary
                    )
                    Text(
                        text = when (uiState.biometricAvailability) {
                            BiometricAvailability.AVAILABLE -> "Siap digunakan untuk buka kunci cepat."
                            BiometricAvailability.NOT_ENROLLED -> "Belum terdaftar di pengaturan perangkat."
                            BiometricAvailability.UNAVAILABLE -> "Sensor biometrik tidak tersedia."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary
                    )
                }
                Switch(
                    checked = uiState.biometricEnabled,
                    enabled = uiState.biometricAvailability == BiometricAvailability.AVAILABLE,
                    onCheckedChange = onSetBiometricEnabled,
                    modifier = Modifier.testTag("onboarding_biometric_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = VaultObsidian,
                        checkedTrackColor = VaultEmerald
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Layer 2: TOTP Offline Pairing Card
        VaultGlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = if (uiState.totpVerified) VaultEmerald else VaultBorderSubtle
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kunci Darurat TOTP Offline",
                    style = MaterialTheme.typography.titleMedium,
                    color = VaultTextPrimary
                )
                VaultStatusBadge(
                    label = if (uiState.totpVerified) "Terverifikasi" else "30d • SHA1",
                    color = if (uiState.totpVerified) VaultEmeraldBright else VaultAmber
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (uiState.totpVerified) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VaultEmerald.copy(alpha = 0.12f))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = VaultEmeraldBright,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "TOTP terpasang & disegel. QR Code otomatis disembunyikan demi keamanan perangkat Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextPrimary
                    )
                }
            } else {
                Text(
                    text = "Pindai QR ini menggunakan Aegis, Ente Auth, atau Google Authenticator di ponsel kedua, lalu masukkan 6 digit kode untuk konfirmasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    QrCodeCard(matrix = uiState.totpQrMatrix)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Copyable Base32 Secret
                val formattedSecret = remember(uiState.totpSecretBase32) {
                    TotpGenerator.formatSecretForDisplay(uiState.totpSecretBase32)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(VaultSlateNavy)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "KUNCI BASE32",
                            style = MaterialTheme.typography.labelSmall,
                            color = VaultTextSecondary
                        )
                        Text(
                            text = formattedSecret,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = VaultEmeraldBright
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(uiState.totpSecretBase32))
                            Toast.makeText(context, "Kunci TOTP disalin", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("copy_totp_secret_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin kunci TOTP",
                            tint = VaultTextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Sync window progress indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Interval sinkronisasi 30 detik",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary
                    )
                    Text(
                        text = "${remainingSecs}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = VaultEmeraldBright
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = VaultEmerald,
                    trackColor = VaultSlateNavy
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = totpCodeInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        totpCodeInput = digits
                        totpError = null
                        if (digits.length == 6) {
                            val ok = onVerifyTotp(digits)
                            if (!ok) {
                                totpError = "Kode belum cocok. Pastikan jam perangkat sinkron."
                            }
                        }
                    },
                    label = { Text("Konfirmasi 6 Digit Kode Authenticator") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = totpError != null,
                    supportingText = totpError?.let { msg -> { Text(msg, color = VaultRose) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_totp_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VaultEmerald,
                        unfocusedBorderColor = VaultBorderSubtle
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        VaultPrimaryButton(
            text = if (uiState.totpVerified) "Lanjut ke Panduan Izin" else "Lanjut (Atur TOTP Nanti)",
            icon = Icons.AutoMirrored.Rounded.ArrowForward,
            onClick = onContinue,
            testTag = "onboarding_recovery_next",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun PermissionWizardStep(
    uiState: VaultUiState,
    onRefreshPermissions: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val perms = uiState.permissionStatus

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Panduan Izin 3 Lapis",
            style = MaterialTheme.typography.headlineMedium,
            color = VaultTextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Aktifkan izin standar Android berikut agar Status Bar Shield dan Watchdog berjalan optimal tanpa Accessibility Service.",
            style = MaterialTheme.typography.bodyMedium,
            color = VaultTextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        PermissionActionCard(
            icon = Icons.Rounded.Layers,
            title = "Tampil di Atas Aplikasi Lain",
            subtitle = "Untuk Status Bar Shield & Layar Kunci Watchdog.",
            granted = perms.hasOverlay,
            testTag = "perm_overlay_button",
            onClick = { PermissionHelper.openOverlaySettings(context) }
        )
        Spacer(modifier = Modifier.height(10.dp))

        PermissionActionCard(
            icon = Icons.Rounded.QueryStats,
            title = "Akses Penggunaan (Usage Access)",
            subtitle = "Mendeteksi perpindahan aplikasi di luar whitelist (300ms).",
            granted = perms.hasUsageStats,
            testTag = "perm_usage_button",
            onClick = { PermissionHelper.openUsageAccessSettings(context) }
        )
        Spacer(modifier = Modifier.height(10.dp))

        PermissionActionCard(
            icon = Icons.Rounded.BatteryChargingFull,
            title = "Pengecualian Optimasi Baterai",
            subtitle = "Mencegah sistem mematikan Watchdog di latar belakang.",
            granted = perms.hasBatteryExemption,
            testTag = "perm_battery_button",
            onClick = { PermissionHelper.openBatteryOptimizationSettings(context) }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Spacer(modifier = Modifier.height(10.dp))
            var requestedNotifOnce by remember { mutableStateOf(false) }
            PermissionActionCard(
                icon = Icons.Rounded.NotificationsActive,
                title = "Notifikasi Layanan Aktif",
                subtitle = "Menampilkan indikator permanen saat Mode Terbatas berjalan.",
                granted = perms.hasNotifications,
                testTag = "perm_notification_button",
                onClick = {
                    if (perms.hasNotifications || requestedNotifOnce) {
                        PermissionHelper.openNotificationSettings(context)
                    } else {
                        requestedNotifOnce = true
                        runCatching {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }.onFailure {
                            PermissionHelper.openNotificationSettings(context)
                        }
                    }
                }
            )
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(20.dp))

        VaultPrimaryButton(
            text = if (perms.allCoreGranted) "Masuk ke Dashboard VaultMode" else "Selesai & Masuk Dashboard",
            icon = Icons.Rounded.Security,
            onClick = onFinish,
            testTag = "onboarding_finish_button",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun PermissionActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    VaultGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        borderColor = if (granted) VaultEmerald.copy(alpha = 0.65f) else VaultBorderSubtle,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (granted) VaultEmerald.copy(alpha = 0.16f) else VaultAmber.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (granted) VaultEmeraldBright else VaultAmber,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = VaultTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            VaultStatusBadge(
                label = if (granted) "Aktif" else "Atur",
                color = if (granted) VaultEmeraldBright else VaultAmber
            )
        }
    }
}
