package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VaultProfileEntity
import com.example.system.InstalledAppInfo
import com.example.ui.VaultUiState
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.ProfileTemplateEditorSheet
import com.example.ui.components.VaultHairlineDivider
import com.example.ui.components.formatDurationCompact
import com.example.ui.components.profileIconFor
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultBorderSubtle
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultSlateHigh
import com.example.ui.theme.VaultSlateNavy
import com.example.ui.theme.VaultSurfaceLow
import com.example.ui.theme.VaultTextMuted
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary

private enum class AppFilterTab(val label: String) {
    ALL("Semua"),
    ALLOWED("Diizinkan"),
    SENSITIVE("Sensitif")
}

@Composable
fun AppsWhitelistScreen(
    uiState: VaultUiState,
    onSelectProfile: (Long) -> Unit,
    onToggleApp: (String) -> Unit,
    onCreateProfile: (String, String, String, Int, Set<String>) -> Unit,
    onUpdateProfile: (VaultProfileEntity, String, String, String, Int, Set<String>) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onReloadApps: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val selectedProfile = uiState.selectedProfile
    val allowedPackages = selectedProfile?.allowedPackageSet() ?: emptySet()

    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf(AppFilterTab.ALL) }
    var sensitiveWarningApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var showCreateProfileSheet by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<VaultProfileEntity?>(null) }

    val filteredApps = remember(uiState.installedApps, query, filterTab, allowedPackages) {
        uiState.installedApps.filter { app ->
            val matchesQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchesFilter = when (filterTab) {
                AppFilterTab.ALL -> true
                AppFilterTab.ALLOWED -> app.packageName in allowedPackages
                AppFilterTab.SENSITIVE -> app.isSensitive
            }
            matchesQuery && matchesFilter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = contentPadding.calculateTopPadding() + 18.dp,
                bottom = contentPadding.calculateBottomPadding()
            )
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Whitelist & Mode",
                    style = MaterialTheme.typography.headlineMedium,
                    color = VaultTextPrimary
                )
                Text(
                    text = "${selectedProfile?.name ?: "-"} • ${allowedPackages.size} aplikasi • ${formatDurationCompact(selectedProfile?.defaultDurationMinutes ?: 60)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
            }
            if (selectedProfile != null) {
                IconButton(
                    onClick = { editingProfile = selectedProfile },
                    modifier = Modifier.testTag("apps_edit_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit template aktif",
                        tint = VaultTextPrimary
                    )
                }
            }
            IconButton(
                onClick = onReloadApps,
                modifier = Modifier.testTag("reload_apps_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Muat ulang aplikasi",
                    tint = VaultTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Profile Switcher Strip + Create Mode Button
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(uiState.profiles, key = { it.id }) { profile ->
                val isSelected = profile.id == selectedProfile?.id
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) VaultSlateHigh else VaultSurfaceLow)
                        .border(
                            1.dp,
                            if (isSelected) VaultEmerald else VaultBorderSubtle,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectProfile(profile.id) }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = profileIconFor(profile.iconKey),
                        contentDescription = null,
                        tint = if (isSelected) VaultEmeraldBright else VaultTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) VaultTextPrimary else VaultTextSecondary
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("create_profile_chip")
                        .clip(RoundedCornerShape(10.dp))
                        .background(VaultEmerald.copy(alpha = 0.14f))
                        .border(1.dp, VaultEmerald.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .clickable { showCreateProfileSheet = true }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = VaultEmeraldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Mode Baru",
                        style = MaterialTheme.typography.labelMedium,
                        color = VaultEmeraldBright
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cari aplikasi...", color = VaultTextMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = VaultTextSecondary) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hapus", tint = VaultTextSecondary)
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("apps_search_field"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = VaultSurfaceLow,
                unfocusedContainerColor = VaultSurfaceLow,
                focusedBorderColor = VaultEmerald,
                unfocusedBorderColor = VaultBorderSubtle
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Compact Segmented Filter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(VaultSurfaceLow)
                .border(1.dp, VaultBorderSubtle, RoundedCornerShape(12.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            AppFilterTab.entries.forEach { tab ->
                val active = filterTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) VaultSlateHigh else Color.Transparent)
                        .clickable { filterTab = tab },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            active && tab == AppFilterTab.SENSITIVE -> VaultAmber
                            active -> VaultTextPrimary
                            else -> VaultTextSecondary
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (uiState.isLoadingApps) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VaultEmerald, strokeWidth = 2.dp)
            }
        } else if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = VaultTextMuted, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Tidak ada aplikasi ditemukan", style = MaterialTheme.typography.titleMedium, color = VaultTextSecondary)
                }
            }
        } else {
            // Crisp Flat Hairline List (Anti-slop: no repetitive bordered cards per row!)
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                color = VaultSurfaceLow,
                border = BorderStroke(1.dp, VaultBorderSubtle)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { index, app ->
                        val isAllowed = app.packageName in allowedPackages
                        AppWhitelistFlatRow(
                            app = app,
                            isAllowed = isAllowed,
                            onToggle = {
                                if (!isAllowed && app.isSensitive) {
                                    sensitiveWarningApp = app
                                } else {
                                    onToggleApp(app.packageName)
                                }
                            }
                        )
                        if (index < filteredApps.lastIndex) {
                            VaultHairlineDivider(modifier = Modifier.padding(start = 70.dp))
                        }
                    }
                }
            }
        }
    }

    sensitiveWarningApp?.let { targetApp ->
        AlertDialog(
            onDismissRequest = { sensitiveWarningApp = null },
            containerColor = VaultSurfaceLow,
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = VaultAmber) },
            title = { Text("Peringatan Aplikasi Sensitif", color = VaultTextPrimary) },
            text = {
                Text(
                    text = "\"${targetApp.label}\" terdeteksi sebagai ${targetApp.sensitiveReason ?: "aplikasi sistem sensitif"}. Mengizinkan aplikasi ini dapat membuka celah akses sistem selama Mode Terbatas. Tetap izinkan?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaultTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onToggleApp(targetApp.packageName)
                        sensitiveWarningApp = null
                    },
                    modifier = Modifier.testTag("confirm_sensitive_app_button")
                ) {
                    Text("Tetap Izinkan", color = VaultAmber)
                }
            },
            dismissButton = {
                TextButton(onClick = { sensitiveWarningApp = null }) {
                    Text("Batal", color = VaultEmeraldBright)
                }
            }
        )
    }

    if (showCreateProfileSheet) {
        ProfileTemplateEditorSheet(
            editingProfile = null,
            installedApps = uiState.installedApps,
            onDismiss = { showCreateProfileSheet = false },
            onSave = { name, desc, iconKey, duration, packages ->
                onCreateProfile(name, desc, iconKey, duration, packages)
            }
        )
    }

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
}

@Composable
private fun AppWhitelistFlatRow(
    app: InstalledAppInfo,
    isAllowed: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_row_${app.packageName}")
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconAvatar(
            drawable = app.icon,
            contentDescription = app.label,
            size = 40.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium,
                color = VaultTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (app.isSensitive) "${app.sensitiveReason ?: "Sistem Sensitif"} • ${app.packageName}" else app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = if (app.isSensitive) VaultAmber else VaultTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = isAllowed,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = VaultObsidian,
                checkedTrackColor = if (app.isSensitive) VaultAmber else VaultEmerald,
                uncheckedThumbColor = VaultTextSecondary,
                uncheckedTrackColor = VaultSlateNavy
            )
        )
    }
}
