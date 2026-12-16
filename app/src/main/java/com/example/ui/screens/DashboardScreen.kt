package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SecurityEventType
import com.example.data.VaultProfileEntity
import com.example.system.PermissionHelper
import com.example.ui.VaultUiState
import com.example.ui.components.CustomDurationBottomSheet
import com.example.ui.components.ProfileTemplateEditorSheet
import com.example.ui.components.VaultGlassCard
import com.example.ui.components.VaultHairlineDivider
import com.example.ui.components.VaultPrimaryButton
import com.example.ui.components.formatDurationCompact
import com.example.ui.components.formatDurationReadable
import com.example.ui.components.profileIconFor
import com.example.ui.components.profileTintFor
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultBorderGlow
import com.example.ui.theme.VaultBorderSubtle
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultMidnight
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultRose
import com.example.ui.theme.VaultSlateHigh
import com.example.ui.theme.VaultSlateNavy
import com.example.ui.theme.VaultSurfaceLow
import com.example.ui.theme.VaultTextMuted
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_DURATIONS = listOf(
    30 to "30m",
    60 to "1j",
    120 to "2j",
    0 to "∞"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: VaultUiState,
    onSelectProfile: (Long) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onCreateProfile: (String, String, String, Int, Set<String>) -> Unit,
    onUpdateProfile: (VaultProfileEntity, String, String, String, Int, Set<String>) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onActivateRestrictedMode: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToSecurity: () -> Unit,
    onDismissStatusBanner: () -> Unit,
    onDismissRestoreLauncherPrompt: () -> Unit,
    onRefreshPermissions: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val selectedProfile = uiState.selectedProfile
    val selectedAppCount = selectedProfile?.allowedPackageSet()?.size ?: 0
    val perms = uiState.permissionStatus

    var showPreFlightSheet by remember { mutableStateOf(false) }
    var showCustomDurationSheet by remember { mutableStateOf(false) }
    var showCreateTemplateSheet by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<VaultProfileEntity?>(null) }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { onRefreshPermissions() }

    val isCustomDurationSelected = uiState.selectedDurationMinutes !in listOf(30, 60, 120, 0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // 1. Minimalist Editorial Header + 3-Layer Telemetry Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "VaultMode",
                        style = MaterialTheme.typography.headlineLarge,
                        color = VaultTextPrimary
                    )
                    Text(
                        text = if (perms.allCoreGranted) "Semua lapisan perlindungan siap" else "${perms.coreGrantedCount} dari 3 izin inti aktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary
                    )
                }

                // Restrained 3-dot Hardware Layer Telemetry indicator
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(VaultSurfaceLow)
                        .border(1.dp, VaultBorderSubtle, RoundedCornerShape(10.dp))
                        .clickable { onNavigateToSecurity() }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("dashboard_readiness_badge"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelemetryDot("L1", perms.isDefaultLauncher)
                    TelemetryDot("L2", perms.hasOverlay)
                    TelemetryDot("L3", perms.hasUsageStats)
                }
            }
        }

        // Optional status notification banner
        if (!uiState.statusBannerMessage.isNullOrBlank()) {
            item {
                VaultGlassCard(
                    borderColor = VaultAmber.copy(alpha = 0.45f),
                    containerColor = VaultSurfaceLow,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = VaultAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = uiState.statusBannerMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissStatusBanner) {
                            Text("Tutup", color = VaultAmber)
                        }
                    }
                }
            }
        }

        // Restore Default Launcher prompt after exiting Restricted Mode
        if (uiState.showRestoreLauncherPrompt) {
            item {
                VaultGlassCard(
                    borderColor = VaultEmerald.copy(alpha = 0.55f),
                    containerColor = VaultSurfaceLow,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "Mode Terbatas Dinonaktifkan",
                        style = MaterialTheme.typography.titleMedium,
                        color = VaultTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Kembalikan Launcher bawaan perangkat Anda sekarang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VaultPrimaryButton(
                            text = "Kembalikan Launcher",
                            icon = Icons.Rounded.Home,
                            onClick = {
                                onDismissRestoreLauncherPrompt()
                                PermissionHelper.openDefaultHomeSettings(context)
                            },
                            testTag = "restore_launcher_button",
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                        OutlinedButton(
                            onClick = onDismissRestoreLauncherPrompt,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VaultBorderSubtle),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Nanti", color = VaultTextSecondary)
                        }
                    }
                }
            }
        }

        // 2. Precision Command Surface (Bento-style Asymmetric Readout + Primary Action)
        item {
            VaultGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                borderColor = VaultBorderSubtle,
                containerColor = VaultSurfaceLow,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                // Top Row: Active Profile Title + Quick Edit Pencil
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MODE AKTIF",
                            style = MaterialTheme.typography.labelSmall,
                            color = VaultTextMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = selectedProfile?.name ?: "Belum Ada Mode",
                            style = MaterialTheme.typography.headlineMedium,
                            color = VaultTextPrimary
                        )
                        if (!selectedProfile?.description.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = selectedProfile!!.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = VaultTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (selectedProfile != null) {
                        IconButton(
                            onClick = { editingProfile = selectedProfile },
                            modifier = Modifier
                                .testTag("edit_active_profile_button")
                                .clip(RoundedCornerShape(12.dp))
                                .background(VaultSlateNavy)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit mode aktif",
                                tint = VaultTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Crisp 2-Column Metric Split (Apps Allowed | Auto-Expire Timer)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(VaultMidnight)
                        .border(1.dp, VaultBorderSubtle, RoundedCornerShape(14.dp))
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToApps() }
                    ) {
                        Text(
                            text = "WHITELIST",
                            style = MaterialTheme.typography.labelSmall,
                            color = VaultTextMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = selectedAppCount.toString(),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = VaultTextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Aplikasi",
                                style = MaterialTheme.typography.bodySmall,
                                color = VaultTextSecondary,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(VaultBorderSubtle)
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showCustomDurationSheet = true }
                            .padding(start = 16.dp)
                    ) {
                        Text(
                            text = "AUTO-EXPIRE",
                            style = MaterialTheme.typography.labelSmall,
                            color = VaultTextMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatDurationReadable(uiState.selectedDurationMinutes),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = if (uiState.selectedDurationMinutes > 0) VaultEmeraldBright else VaultAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Solid Crisp Primary CTA
                VaultPrimaryButton(
                    text = "Aktifkan Mode Terbatas",
                    icon = Icons.Rounded.Lock,
                    enabled = selectedProfile != null && selectedAppCount > 0,
                    onClick = {
                        if (!perms.allCoreGranted || !perms.isDefaultLauncher) {
                            showPreFlightSheet = true
                        } else {
                            onActivateRestrictedMode()
                        }
                    },
                    testTag = "activate_restricted_mode_button",
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(visible = selectedAppCount == 0) {
                    Text(
                        text = "Tambahkan minimal 1 aplikasi ke template ini untuk mengaktifkan Mode Terbatas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultAmber,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }

        // 3. Template Modes Carousel (+ Create Custom Template right on Dashboard)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Template Mode",
                    style = MaterialTheme.typography.titleLarge,
                    color = VaultTextPrimary
                )
                TextButton(
                    onClick = { showCreateTemplateSheet = true },
                    modifier = Modifier.testTag("dashboard_create_template_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = VaultEmeraldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Mode Baru", color = VaultEmeraldBright)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.profiles, key = { it.id }) { profile ->
                    MinimalProfileTile(
                        profile = profile,
                        selected = profile.id == selectedProfile?.id,
                        onSelect = { onSelectProfile(profile.id) },
                        onEdit = { editingProfile = profile }
                    )
                }
                item {
                    CreateTemplateTile(onClick = { showCreateTemplateSheet = true })
                }
            }
        }

        // 4. Auto-Expire Segmented Selector with Custom Duration Sheet Trigger
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Batas Waktu Sesi",
                    style = MaterialTheme.typography.titleLarge,
                    color = VaultTextPrimary
                )
                TextButton(
                    onClick = { showCustomDurationSheet = true },
                    modifier = Modifier.testTag("open_custom_duration_link")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = VaultTextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Atur Kustom", color = VaultTextSecondary)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VaultSurfaceLow)
                    .border(1.dp, VaultBorderSubtle, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QUICK_DURATIONS.forEach { (minutes, label) ->
                    val selected = uiState.selectedDurationMinutes == minutes
                    DurationSegment(
                        label = label,
                        selected = selected,
                        testTag = "duration_chip_$minutes",
                        onClick = { onSelectDuration(minutes) },
                        modifier = Modifier.weight(1f)
                    )
                }
                DurationSegment(
                    label = if (isCustomDurationSelected) formatDurationCompact(uiState.selectedDurationMinutes) else "Kustom",
                    selected = isCustomDurationSelected,
                    testTag = "duration_chip_custom",
                    onClick = { showCustomDurationSheet = true },
                    modifier = Modifier.weight(1.25f)
                )
            }
        }

        // 5. Flat Hairline Activity Feed (Linear / iOS Settings Aesthetic)
        item {
            Text(
                text = "Aktivitas Terbaru",
                style = MaterialTheme.typography.titleLarge,
                color = VaultTextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            val recent = uiState.securityLogs.take(4)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = VaultSurfaceLow,
                border = BorderStroke(1.dp, VaultBorderSubtle)
            ) {
                if (recent.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(VaultEmerald)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Belum ada log sesi atau blokir aplikasi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextSecondary
                        )
                    }
                } else {
                    Column {
                        recent.forEachIndexed { idx, log ->
                            val dotColor = when (log.eventType) {
                                SecurityEventType.BLOCKED_APP, SecurityEventType.AUTH_FAILED -> VaultRose
                                SecurityEventType.ACTIVATED -> VaultAmber
                                else -> VaultEmerald
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = VaultTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = log.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VaultTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = formatShortTime(log.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VaultTextMuted
                                )
                            }
                            if (idx < recent.lastIndex) {
                                VaultHairlineDivider(modifier = Modifier.padding(start = 35.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom Duration Picker Sheet
    if (showCustomDurationSheet) {
        CustomDurationBottomSheet(
            initialMinutes = uiState.selectedDurationMinutes,
            onDismiss = { showCustomDurationSheet = false },
            onConfirmMinutes = { minutes ->
                onSelectDuration(minutes)
                showCustomDurationSheet = false
            }
        )
    }

    // Create New Custom Template Sheet
    if (showCreateTemplateSheet) {
        ProfileTemplateEditorSheet(
            editingProfile = null,
            installedApps = uiState.installedApps,
            onDismiss = { showCreateTemplateSheet = false },
            onSave = { name, desc, iconKey, duration, packages ->
                onCreateProfile(name, desc, iconKey, duration, packages)
            }
        )
    }

    // Edit Existing Template Sheet
    editingProfile?.let { profileToEdit ->
        ProfileTemplateEditorSheet(
            editingProfile = profileToEdit,
            installedApps = uiState.installedApps,
            onDismiss = { editingProfile = null },
            onSave = { name, desc, iconKey, duration, packages ->
                onUpdateProfile(profileToEdit, name, desc, iconKey, duration, packages)
            },
            onDelete = if (!profileToEdit.isPreset) { id -> onDeleteProfile(id) } else null
        )
    }

    // Pre-flight Sheet for missing system permissions
    if (showPreFlightSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPreFlightSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = VaultSurfaceLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = VaultAmber)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Lengkapi Izin Perlindungan",
                        style = MaterialTheme.typography.titleLarge,
                        color = VaultTextPrimary
                    )
                }
                Text(
                    text = "Aktifkan izin yang belum menyala agar pemblokiran tombol Home dan Pengaturan bekerja maksimal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))

                if (!perms.isDefaultLauncher) {
                    PermissionActionCard(
                        icon = Icons.Rounded.Home,
                        title = "Default Home App",
                        subtitle = "Mengunci tombol Home ke Launcher VaultMode.",
                        granted = false,
                        testTag = "preflight_home_btn",
                        onClick = {
                            val roleIntent = PermissionHelper.buildRequestHomeRoleIntent(context)
                            if (roleIntent != null) homeRoleLauncher.launch(roleIntent)
                            else PermissionHelper.openDefaultHomeSettings(context)
                        }
                    )
                }
                if (!perms.hasOverlay) {
                    PermissionActionCard(
                        icon = Icons.Rounded.Layers,
                        title = "Tampil di Atas Aplikasi Lain",
                        subtitle = "Pelindung status bar dan izin peluncuran layar blokir.",
                        granted = false,
                        testTag = "preflight_overlay_btn",
                        onClick = { PermissionHelper.openOverlaySettings(context) }
                    )
                }
                if (!perms.hasUsageStats) {
                    PermissionActionCard(
                        icon = Icons.Rounded.QueryStats,
                        title = "Akses Penggunaan (Usage Access)",
                        subtitle = "Mendeteksi Pengaturan dan aplikasi di luar whitelist.",
                        granted = false,
                        testTag = "preflight_usage_btn",
                        onClick = { PermissionHelper.openUsageAccessSettings(context) }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                VaultPrimaryButton(
                    text = "Lanjutkan Aktifkan Mode Terbatas",
                    icon = Icons.Rounded.Lock,
                    onClick = {
                        showPreFlightSheet = false
                        onActivateRestrictedMode()
                    },
                    testTag = "preflight_confirm_activate",
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { showPreFlightSheet = false },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VaultBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Batal", color = VaultTextSecondary)
                }
            }
        }
    }
}

@Composable
private fun TelemetryDot(label: String, ready: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (ready) VaultEmerald else VaultAmber)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (ready) VaultTextPrimary else VaultTextSecondary
        )
    }
}

@Composable
private fun DurationSegment(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) VaultSlateHigh else Color.Transparent,
        animationSpec = tween(180),
        label = "segBg"
    )
    Box(
        modifier = modifier
            .height(44.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) VaultEmerald.copy(alpha = 0.6f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp,
            color = if (selected) VaultEmeraldBright else VaultTextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun MinimalProfileTile(
    profile: VaultProfileEntity,
    selected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.985f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "tileScale"
    )
    val tint = profileTintFor(profile.iconKey)
    val appCount = profile.allowedPackageSet().size

    Surface(
        modifier = Modifier
            .width(164.dp)
            .scale(scale)
            .testTag("profile_card_${profile.id}")
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) VaultSlateNavy else VaultSurfaceLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) VaultEmerald else VaultBorderSubtle
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = profileIconFor(profile.iconKey),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = formatDurationCompact(profile.defaultDurationMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) VaultEmeraldBright else VaultTextMuted
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = profile.name,
                style = MaterialTheme.typography.titleMedium,
                color = VaultTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$appCount app",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Edit ${profile.name}",
                    tint = VaultTextMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onEdit)
                )
            }
        }
    }
}

@Composable
private fun CreateTemplateTile(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .width(128.dp)
            .height(114.dp)
            .testTag("create_template_tile")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = VaultMidnight,
        border = BorderStroke(1.dp, VaultBorderGlow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(VaultSurfaceLow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Buat mode sendiri",
                    tint = VaultEmeraldBright
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Buat Mode",
                style = MaterialTheme.typography.labelMedium,
                color = VaultTextPrimary
            )
        }
    }
}

fun formatShortTime(timestampMs: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(timestampMs))
}
