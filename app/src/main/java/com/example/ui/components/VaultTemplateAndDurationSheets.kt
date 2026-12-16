package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VaultProfileEntity
import com.example.system.InstalledAppInfo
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
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDurationReadable(minutes: Int): String = when {
    minutes <= 0 -> "Tanpa Batas"
    minutes < 60 -> "$minutes Mnt"
    minutes % 60 == 0 -> "${minutes / 60} Jam"
    else -> "${minutes / 60}j ${minutes % 60}m"
}

fun formatDurationCompact(minutes: Int): String = when {
    minutes <= 0 -> "∞"
    minutes < 60 -> "${minutes}m"
    minutes % 60 == 0 -> "${minutes / 60}j"
    else -> "${minutes / 60}j${minutes % 60}m"
}

/**
 * Precision custom duration picker allowing exact Hours (0..23) and Minutes (0..59)
 * plus one-tap quick presets and Unlimited toggle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDurationBottomSheet(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirmMinutes: (Int) -> Unit
) {
    var isUnlimited by remember { mutableStateOf(initialMinutes <= 0) }
    var hours by remember { mutableIntStateOf(if (initialMinutes > 0) (initialMinutes / 60).coerceIn(0, 23) else 0) }
    var minutes by remember { mutableIntStateOf(if (initialMinutes > 0) (initialMinutes % 60).coerceIn(0, 59) else 45) }

    val totalMinutes = if (isUnlimited) 0 else (hours * 60 + minutes).coerceAtLeast(1)
    val expireClockText = remember(totalMinutes) {
        if (totalMinutes <= 0) {
            "Tidak akan berakhir otomatis"
        } else {
            val targetMs = System.currentTimeMillis() + totalMinutes * 60_000L
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(targetMs))
            "Berakhir otomatis sekitar pukul $timeStr"
        }
    }

    val quickChips = listOf(
        15 to "15m",
        30 to "30m",
        45 to "45m",
        60 to "1j",
        90 to "1j 30m",
        120 to "2j",
        180 to "3j",
        0 to "Tanpa Batas"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = VaultSurfaceLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Atur Batas Waktu Expired",
                        style = MaterialTheme.typography.titleLarge,
                        color = VaultTextPrimary
                    )
                    Text(
                        text = expireClockText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isUnlimited) VaultAmber else VaultEmeraldBright
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = VaultTextSecondary)
                }
            }

            // Quick preset row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickChips) { (mins, label) ->
                    val active = (mins == 0 && isUnlimited) || (!isUnlimited && totalMinutes == mins)
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) VaultEmerald else VaultMidnight)
                            .border(1.dp, if (active) VaultEmerald else VaultBorderSubtle, RoundedCornerShape(10.dp))
                            .clickable {
                                if (mins == 0) {
                                    isUnlimited = true
                                } else {
                                    isUnlimited = false
                                    hours = mins / 60
                                    minutes = mins % 60
                                }
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) VaultObsidian else VaultTextPrimary
                        )
                    }
                }
            }

            // Precision Hours & Minutes Steppers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(VaultMidnight)
                    .border(1.dp, VaultBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeStepperColumn(
                    label = "JAM",
                    value = if (isUnlimited) 0 else hours,
                    enabled = !isUnlimited,
                    onDecrement = {
                        isUnlimited = false
                        hours = if (hours > 0) hours - 1 else 23
                    },
                    onIncrement = {
                        isUnlimited = false
                        hours = (hours + 1) % 24
                    },
                    testTagPrefix = "duration_hours"
                )

                Text(
                    text = ":",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    color = VaultTextSecondary
                )

                TimeStepperColumn(
                    label = "MENIT",
                    value = if (isUnlimited) 0 else minutes,
                    enabled = !isUnlimited,
                    onDecrement = {
                        isUnlimited = false
                        minutes = if (minutes >= 5) minutes - 5 else 55
                    },
                    onIncrement = {
                        isUnlimited = false
                        minutes = (minutes + 5) % 60
                    },
                    testTagPrefix = "duration_minutes"
                )
            }

            // Fine +1m / -1m nudges for exact minute control
            if (!isUnlimited) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(-1 to "-1 mnt", 1 to "+1 mnt", 10 to "+10 mnt", 30 to "+30 mnt").forEach { (delta, lbl) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VaultSlateNavy)
                                .clickable {
                                    val next = (hours * 60 + minutes + delta).coerceIn(1, 23 * 60 + 59)
                                    hours = next / 60
                                    minutes = next % 60
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium,
                                color = VaultTextPrimary
                            )
                        }
                    }
                }
            }

            VaultPrimaryButton(
                text = "Terapkan (${formatDurationReadable(totalMinutes)})",
                icon = Icons.Rounded.Timer,
                onClick = { onConfirmMinutes(totalMinutes) },
                testTag = "confirm_custom_duration_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TimeStepperColumn(
    label: String,
    value: Int,
    enabled: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VaultTextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier
                    .testTag("${testTagPrefix}_dec")
                    .clip(CircleShape)
                    .background(VaultSlateNavy)
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Kurangi $label", tint = VaultTextPrimary)
            }
            Text(
                text = value.toString().padStart(2, '0'),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = if (enabled) VaultTextPrimary else VaultTextSecondary.copy(alpha = 0.4f)
            )
            IconButton(
                onClick = onIncrement,
                modifier = Modifier
                    .testTag("${testTagPrefix}_inc")
                    .clip(CircleShape)
                    .background(VaultSlateNavy)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah $label", tint = VaultTextPrimary)
            }
        }
    }
}

/**
 * Complete Custom Mode / Template Builder & Editor:
 * Configure Name, Description, Icon, Custom Auto-Expire Duration, and Whitelisted Apps in one unified flow!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileTemplateEditorSheet(
    editingProfile: VaultProfileEntity?,
    installedApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        description: String,
        iconKey: String,
        durationMinutes: Int,
        allowedPackages: Set<String>
    ) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val isEditing = editingProfile != null
    var name by remember(editingProfile) { mutableStateOf(editingProfile?.name ?: "") }
    var description by remember(editingProfile) { mutableStateOf(editingProfile?.description ?: "") }
    var iconKey by remember(editingProfile) { mutableStateOf(editingProfile?.iconKey ?: "guest") }
    var durationMinutes by remember(editingProfile) {
        mutableIntStateOf(editingProfile?.defaultDurationMinutes ?: 60)
    }
    var selectedPackages by remember(editingProfile) {
        mutableStateOf(editingProfile?.allowedPackageSet() ?: emptySet())
    }
    var appQuery by remember { mutableStateOf("") }
    var showDurationSheet by remember { mutableStateOf(false) }
    var sensitiveConfirmApp by remember { mutableStateOf<InstalledAppInfo?>(null) }

    val filteredApps = remember(installedApps, appQuery) {
        if (appQuery.isBlank()) installedApps
        else installedApps.filter {
            it.label.contains(appQuery, ignoreCase = true) ||
                it.packageName.contains(appQuery, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = VaultSurfaceLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEditing) "Edit Template Mode" else "Buat Template Mode Baru",
                        style = MaterialTheme.typography.titleLarge,
                        color = VaultTextPrimary
                    )
                    Text(
                        text = "Atur nama, batas waktu expired, dan aplikasi yang diizinkan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary
                    )
                }
                if (isEditing && editingProfile != null && !editingProfile.isPreset && onDelete != null) {
                    IconButton(
                        onClick = {
                            onDelete(editingProfile.id)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("editor_delete_profile")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus mode", tint = VaultRose)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = VaultTextSecondary)
                }
            }

            // Name & Description
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(28) },
                label = { Text("Nama Mode (mis. Mode Belajar / Pinjam Adik)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("template_name_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultEmerald,
                    unfocusedBorderColor = VaultBorderSubtle
                )
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(80) },
                label = { Text("Catatan singkat (opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultEmerald,
                    unfocusedBorderColor = VaultBorderSubtle
                )
            )

            // Icon Picker
            Text(
                text = "Ikon Mode",
                style = MaterialTheme.typography.labelLarge,
                color = VaultTextSecondary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ALL_TEMPLATE_ICON_KEYS) { key ->
                    val active = key == iconKey
                    val tint = profileTintFor(key)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) tint.copy(alpha = 0.18f) else VaultMidnight)
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) tint else VaultBorderSubtle,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = profileIconFor(key),
                            contentDescription = key,
                            tint = if (active) tint else VaultTextSecondary
                        )
                    }
                }
            }

            // Default Expired Duration Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Batas Waktu Expired",
                    style = MaterialTheme.typography.labelLarge,
                    color = VaultTextSecondary
                )
                Text(
                    text = formatDurationReadable(durationMinutes),
                    style = MaterialTheme.typography.labelLarge,
                    color = VaultEmeraldBright
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickDurs = listOf(30 to "30m", 60 to "1j", 120 to "2j", 0 to "∞")
                quickDurs.forEach { (mins, lbl) ->
                    val selected = durationMinutes == mins
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) VaultEmerald else VaultMidnight)
                            .border(1.dp, if (selected) VaultEmerald else VaultBorderSubtle, RoundedCornerShape(10.dp))
                            .clickable { durationMinutes = mins },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) VaultObsidian else VaultTextPrimary
                        )
                    }
                }
                val isCustom = durationMinutes !in listOf(30, 60, 120, 0)
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(44.dp)
                        .testTag("template_custom_duration_button")
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCustom) VaultEmerald else VaultSlateNavy)
                        .border(1.dp, if (isCustom) VaultEmerald else VaultBorderGlow, RoundedCornerShape(10.dp))
                        .clickable { showDurationSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isCustom) formatDurationCompact(durationMinutes) else "Kustom",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCustom) VaultObsidian else VaultTextPrimary
                    )
                }
            }

            // Inline Whitelist App Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aplikasi Diizinkan",
                    style = MaterialTheme.typography.labelLarge,
                    color = VaultTextSecondary
                )
                Text(
                    text = "${selectedPackages.size} dipilih",
                    style = MaterialTheme.typography.labelMedium,
                    color = VaultEmeraldBright
                )
            }

            OutlinedTextField(
                value = appQuery,
                onValueChange = { appQuery = it },
                placeholder = { Text("Cari aplikasi untuk template ini...", color = VaultTextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = VaultTextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VaultMidnight,
                    unfocusedContainerColor = VaultMidnight,
                    focusedBorderColor = VaultEmerald,
                    unfocusedBorderColor = VaultBorderSubtle
                )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 260.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VaultMidnight)
                    .border(1.dp, VaultBorderSubtle, RoundedCornerShape(14.dp))
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val checked = app.packageName in selectedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!checked && app.isSensitive) {
                                        sensitiveConfirmApp = app
                                    } else {
                                        selectedPackages = if (checked) {
                                            selectedPackages - app.packageName
                                        } else {
                                            selectedPackages + app.packageName
                                        }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconAvatar(
                                drawable = app.icon,
                                contentDescription = app.label,
                                size = 34.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VaultTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (app.isSensitive) {
                                    Text(
                                        text = app.sensitiveReason ?: "Sistem Sensitif",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VaultAmber
                                    )
                                }
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { wantChecked ->
                                    if (wantChecked && app.isSensitive) {
                                        sensitiveConfirmApp = app
                                    } else {
                                        selectedPackages = if (wantChecked) {
                                            selectedPackages + app.packageName
                                        } else {
                                            selectedPackages - app.packageName
                                        }
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = if (app.isSensitive) VaultAmber else VaultEmerald,
                                    checkmarkColor = VaultObsidian
                                )
                            )
                        }
                        VaultHairlineDivider(modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
            }

            // Save Action
            VaultPrimaryButton(
                text = if (isEditing) "Simpan Perubahan Mode" else "Simpan Template Mode",
                icon = Icons.Rounded.Check,
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(name.trim(), description.trim(), iconKey, durationMinutes, selectedPackages)
                    onDismiss()
                },
                testTag = "save_template_mode_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showDurationSheet) {
        CustomDurationBottomSheet(
            initialMinutes = durationMinutes,
            onDismiss = { showDurationSheet = false },
            onConfirmMinutes = { mins ->
                durationMinutes = mins
                showDurationSheet = false
            }
        )
    }

    sensitiveConfirmApp?.let { target ->
        AlertDialog(
            onDismissRequest = { sensitiveConfirmApp = null },
            containerColor = VaultSurfaceLow,
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = VaultAmber) },
            title = { Text("Izinkan Aplikasi Sensitif?", color = VaultTextPrimary) },
            text = {
                Text(
                    "\"${target.label}\" adalah ${target.sensitiveReason ?: "aplikasi sistem sensitif"}. Tetap masukkan ke template ini?",
                    color = VaultTextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedPackages = selectedPackages + target.packageName
                    sensitiveConfirmApp = null
                }) {
                    Text("Tetap Izinkan", color = VaultAmber)
                }
            },
            dismissButton = {
                TextButton(onClick = { sensitiveConfirmApp = null }) {
                    Text("Batal", color = VaultEmeraldBright)
                }
            }
        )
    }
}
