package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SecurityEventType
import com.example.data.SecurityLogEntity
import com.example.security.BiometricAvailability
import com.example.security.PrimaryLockType
import com.example.security.TotpGenerator
import com.example.system.PermissionHelper
import com.example.ui.VaultUiState
import com.example.ui.components.QrCodeCard
import com.example.ui.components.VaultGlassCard
import com.example.ui.components.VaultStatusBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultBorderSubtle
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultRose
import com.example.ui.theme.VaultSlateNavy
import com.example.ui.theme.VaultSurfaceLow
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LogFilter(val label: String) {
    ALL("Semua"),
    BLOCKED("Diblokir"),
    SESSIONS("Sesi")
}

@Composable
fun ActivityLogScreen(
    uiState: VaultUiState,
    onClearLogs: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var filter by remember { mutableStateOf(LogFilter.ALL) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filtered = remember(uiState.securityLogs, filter) {
        uiState.securityLogs.filter { log ->
            when (filter) {
                LogFilter.ALL -> true
                LogFilter.BLOCKED -> log.eventType == SecurityEventType.BLOCKED_APP ||
                    log.eventType == SecurityEventType.AUTH_FAILED
                LogFilter.SESSIONS -> log.eventType == SecurityEventType.ACTIVATED ||
                    log.eventType == SecurityEventType.DEACTIVATED ||
                    log.eventType == SecurityEventType.AUTO_EXPIRED
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding()
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Riwayat Keamanan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = VaultTextPrimary
                )
                Text(
                    text = "${uiState.securityLogs.size} kejadian tercatat secara lokal",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
            }
            if (uiState.securityLogs.isNotEmpty()) {
                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("clear_logs_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Bersihkan riwayat",
                        tint = VaultTextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogFilter.entries.forEach { tab ->
                FilterChip(
                    selected = filter == tab,
                    onClick = { filter = tab },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VaultEmerald.copy(alpha = 0.2f),
                        selectedLabelColor = VaultEmeraldBright,
                        containerColor = VaultSurfaceLow,
                        labelColor = VaultTextSecondary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = VaultTextSecondary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Riwayat Masih Kosong",
                        style = MaterialTheme.typography.titleMedium,
                        color = VaultTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Log aktivasi sesi dan percobaan akses yang dicegah Watchdog akan muncul di sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { log ->
                    SecurityLogCard(log = log)
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = VaultSurfaceLow,
            title = { Text("Bersihkan Riwayat?", color = VaultTextPrimary) },
            text = {
                Text(
                    "Semua catatan sesi dan percobaan akses lokal akan dihapus.",
                    color = VaultTextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onClearLogs()
                    showClearDialog = false
                }) {
                    Text("Hapus", color = VaultRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Batal", color = VaultTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SecurityLogCard(log: SecurityLogEntity) {
    val (icon, color) = when (log.eventType) {
        SecurityEventType.BLOCKED_APP -> Icons.Rounded.Block to VaultRose
        SecurityEventType.AUTH_FAILED -> Icons.Rounded.Lock to VaultRose
        SecurityEventType.ACTIVATED -> Icons.Rounded.Lock to VaultAmber
        SecurityEventType.AUTO_EXPIRED -> Icons.Rounded.Timer to VaultAmber
        else -> Icons.Rounded.LockOpen to VaultEmeraldBright
    }

    val formattedTime = remember(log.timestamp) {
        SimpleDateFormat("dd MMM • HH:mm:ss", Locale("id", "ID")).format(Date(log.timestamp))
    }

    VaultGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = VaultBorderSubtle,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = VaultTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = log.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = color
                )
            }
        }
    }
}

@Composable
fun SecuritySettingsScreen(
    uiState: VaultUiState,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onVerifyTotp: (String) -> Boolean,
    onRequestChangeCredential: () -> Unit,
    onRequestResetTotp: () -> Unit,
    onRefreshPermissions: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val perms = uiState.permissionStatus

    var totpInput by remember { mutableStateOf("") }
    var totpError by remember { mutableStateOf<String?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { onRefreshPermissions() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Keamanan & Izin",
                style = MaterialTheme.typography.headlineMedium,
                color = VaultTextPrimary
            )
            Text(
                text = "Kelola kunci utama, pemulihan TOTP offline, dan izin 3 lapis.",
                style = MaterialTheme.typography.bodySmall,
                color = VaultTextSecondary
            )
        }

        // Primary Lock Card
        item {
            VaultGlassCard(modifier = Modifier.fillMaxWidth()) {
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
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = VaultEmeraldBright
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kunci Utama (${if (uiState.primaryLockType == PrimaryLockType.PIN) "PIN ${uiState.pinLength} Digit" else "Pola"})",
                            style = MaterialTheme.typography.titleMedium,
                            color = VaultTextPrimary
                        )
                        Text(
                            text = "Dilindungi PBKDF2-HMAC-SHA256 + Cooldown Anti Brute-Force.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onRequestChangeCredential,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("change_primary_lock_button")
                ) {
                    Text("Ubah PIN / Ganti ke Pola", color = VaultEmeraldBright)
                }
            }
        }

        // Biometric Card
        item {
            VaultGlassCard(modifier = Modifier.fillMaxWidth()) {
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
                            contentDescription = null,
                            tint = VaultEmeraldBright
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pemulihan Biometrik Lokal",
                            style = MaterialTheme.typography.titleMedium,
                            color = VaultTextPrimary
                        )
                        Text(
                            text = when (uiState.biometricAvailability) {
                                BiometricAvailability.AVAILABLE -> "Sidik jari / wajah terhubung Keystore perangkat."
                                BiometricAvailability.NOT_ENROLLED -> "Daftarkan biometrik di Pengaturan HP."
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
                        modifier = Modifier.testTag("settings_biometric_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VaultObsidian,
                            checkedTrackColor = VaultEmerald
                        )
                    )
                }
            }
        }

        // TOTP Offline Recovery Card (Hides QR after verified per PRD 4.2)
        item {
            VaultGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (uiState.totpVerified) VaultEmerald.copy(alpha = 0.6f) else VaultAmber.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = if (uiState.totpVerified) VaultEmeraldBright else VaultAmber
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TOTP Offline (RFC 6238)",
                            style = MaterialTheme.typography.titleMedium,
                            color = VaultTextPrimary
                        )
                    }
                    VaultStatusBadge(
                        label = if (uiState.totpVerified) "Tersegel" else "Belum Dipasangkan",
                        color = if (uiState.totpVerified) VaultEmeraldBright else VaultAmber
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                if (uiState.totpVerified) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(VaultEmerald.copy(alpha = 0.12f))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = VaultEmeraldBright
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "QR Code disembunyikan secara permanen setelah terverifikasi. Gunakan kode 6 digit di ponsel kedua sebagai pemulihan darurat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onRequestResetTotp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_totp_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = VaultAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset & Pasangkan Ulang TOTP", color = VaultAmber)
                    }
                } else {
                    Text(
                        text = "Pindai QR dengan Authenticator di ponsel kedua lalu masukkan kode 6 digit untuk menyegel kunci TOTP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        QrCodeCard(matrix = uiState.totpQrMatrix)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(VaultSlateNavy)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = TotpGenerator.formatSecretForDisplay(uiState.totpSecretBase32),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = VaultEmeraldBright,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(uiState.totpSecretBase32))
                            Toast.makeText(context, "Kunci Base32 disalin", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin", tint = VaultTextPrimary)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = totpInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(6)
                            totpInput = digits
                            totpError = null
                            if (digits.length == 6) {
                                if (onVerifyTotp(digits)) {
                                    totpInput = ""
                                } else {
                                    totpError = "Kode TOTP tidak cocok."
                                }
                            }
                        },
                        label = { Text("Masukkan 6 Digit Kode Verifikasi") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = totpError != null,
                        supportingText = totpError?.let { msg -> { Text(msg, color = VaultRose) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_totp_verify_input")
                    )
                }
            }
        }

        // System Permissions Section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Izin Arsitektur 3 Lapis",
                style = MaterialTheme.typography.titleLarge,
                color = VaultTextPrimary
            )
        }

        item {
            PermissionActionCard(
                icon = Icons.Rounded.Home,
                title = "Default Home App (Lapisan 1)",
                subtitle = if (perms.isDefaultLauncher) "VaultMode aktif sebagai Launcher utama." else "Setel saat ingin mengunci tombol Home.",
                granted = perms.isDefaultLauncher,
                testTag = "settings_perm_home",
                onClick = {
                    val roleIntent = PermissionHelper.buildRequestHomeRoleIntent(context)
                    if (roleIntent != null) {
                        homeRoleLauncher.launch(roleIntent)
                    } else {
                        PermissionHelper.openDefaultHomeSettings(context)
                    }
                }
            )
        }

        item {
            PermissionActionCard(
                icon = Icons.Rounded.Layers,
                title = "Display Over Other Apps (Lapisan 2)",
                subtitle = "Menampilkan Status Bar Shield & Layar Kunci Watchdog.",
                granted = perms.hasOverlay,
                testTag = "settings_perm_overlay",
                onClick = { PermissionHelper.openOverlaySettings(context) }
            )
        }

        item {
            PermissionActionCard(
                icon = Icons.Rounded.QueryStats,
                title = "Usage Access (Lapisan 3)",
                subtitle = "Memantau perpindahan aplikasi latar depan secara real-time.",
                granted = perms.hasUsageStats,
                testTag = "settings_perm_usage",
                onClick = { PermissionHelper.openUsageAccessSettings(context) }
            )
        }

        item {
            PermissionActionCard(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Pengecualian Optimasi Baterai",
                subtitle = "Menjaga Watchdog tetap hidup saat ponsel terkunci.",
                granted = perms.hasBatteryExemption,
                testTag = "settings_perm_battery",
                onClick = { PermissionHelper.openBatteryOptimizationSettings(context) }
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                var requestedNotifOnce by remember { mutableStateOf(false) }
                PermissionActionCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notifikasi Layanan",
                    subtitle = "Indikator status permanen saat Mode Terbatas berjalan.",
                    granted = perms.hasNotifications,
                    testTag = "settings_perm_notif",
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
        }
    }
}
