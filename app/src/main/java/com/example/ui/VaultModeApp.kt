package com.example.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.VaultAtmosphereBackground
import com.example.ui.screens.ActivityLogScreen
import com.example.ui.screens.AppsWhitelistScreen
import com.example.ui.screens.ChangeCredentialScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RestrictedLauncherScreen
import com.example.ui.screens.SecuritySettingsScreen
import com.example.ui.screens.UnlockAuthScreen
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultSurfaceLow
import com.example.ui.theme.VaultTextSecondary

private enum class OwnerTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Beranda", Icons.Rounded.Shield, Icons.Outlined.Shield),
    APPS("apps", "Aplikasi", Icons.Rounded.Apps, Icons.Outlined.Apps),
    LOGS("logs", "Riwayat", Icons.Rounded.History, Icons.Outlined.History),
    SECURITY("security", "Keamanan", Icons.Rounded.Security, Icons.Outlined.Security)
}

private enum class AuthOverlayFlow {
    NONE,
    EXIT_RESTRICTED_MODE,
    VERIFY_FOR_CHANGE_CREDENTIAL,
    SET_NEW_CREDENTIAL,
    VERIFY_FOR_RESET_TOTP
}

@Composable
fun VaultModeApp(viewModel: VaultViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by remember { mutableStateOf(OwnerTab.DASHBOARD) }
    var authFlow by remember { mutableStateOf(AuthOverlayFlow.NONE) }

    // Refresh permissions & session expiry every time app returns to foreground
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Respond to Watchdog Lock Overlay "Buka Kunci Pemilik" request
    LaunchedEffect(uiState.requestOpenUnlock, uiState.sessionState.isRestrictedActive) {
        if (uiState.requestOpenUnlock && uiState.sessionState.isRestrictedActive) {
            authFlow = AuthOverlayFlow.EXIT_RESTRICTED_MODE
            viewModel.consumeOpenUnlockRequest()
        }
    }

    // Top-level state routing with smooth macro transitions
    val topLayer = when {
        !uiState.isSetupCompleted -> "onboarding"
        authFlow != AuthOverlayFlow.NONE -> "auth_${authFlow.name}"
        uiState.sessionState.isRestrictedActive -> "restricted_launcher"
        else -> "owner_shell"
    }

    AnimatedContent(
        targetState = topLayer,
        transitionSpec = {
            (fadeIn(tween(280)) + scaleIn(tween(280), initialScale = 0.97f)) togetherWith
                (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 1.02f))
        },
        label = "vaultTopLayer"
    ) { layer ->
        when {
            layer == "onboarding" -> {
                OnboardingScreen(
                    uiState = uiState,
                    onSavePrimaryCredential = viewModel::savePrimaryCredential,
                    onSetBiometricEnabled = viewModel::setBiometricEnabled,
                    onVerifyTotp = viewModel::verifyAndSealTotp,
                    onRefreshPermissions = viewModel::refreshSystemStatus,
                    onCompleteSetup = viewModel::completeOnboarding
                )
            }

            layer == "auth_${AuthOverlayFlow.EXIT_RESTRICTED_MODE.name}" -> {
                UnlockAuthScreen(
                    uiState = uiState,
                    title = "Keluar Mode Terbatas",
                    subtitle = "Verifikasi identitas pemilik untuk menghentikan Watchdog dan membuka kembali perangkat.",
                    onVerifyPrimary = viewModel::verifyPrimaryUnlock,
                    onVerifyTotp = viewModel::verifyTotpUnlock,
                    onAuthenticated = { method ->
                        viewModel.deactivateRestrictedMode(method)
                        authFlow = AuthOverlayFlow.NONE
                    },
                    onCancel = { authFlow = AuthOverlayFlow.NONE }
                )
            }

            layer == "auth_${AuthOverlayFlow.VERIFY_FOR_CHANGE_CREDENTIAL.name}" -> {
                UnlockAuthScreen(
                    uiState = uiState,
                    title = "Verifikasi Kunci Saat Ini",
                    subtitle = "Konfirmasi identitas pemilik sebelum mengganti PIN atau Pola.",
                    onVerifyPrimary = viewModel::verifyPrimaryUnlock,
                    onVerifyTotp = viewModel::verifyTotpUnlock,
                    onAuthenticated = { authFlow = AuthOverlayFlow.SET_NEW_CREDENTIAL },
                    onCancel = { authFlow = AuthOverlayFlow.NONE }
                )
            }

            layer == "auth_${AuthOverlayFlow.SET_NEW_CREDENTIAL.name}" -> {
                ChangeCredentialScreen(
                    onSaveNewCredential = { secret, type ->
                        viewModel.savePrimaryCredential(secret, type)
                        Toast.makeText(context, "Kunci utama berhasil diperbarui", Toast.LENGTH_SHORT).show()
                        authFlow = AuthOverlayFlow.NONE
                    },
                    onCancel = { authFlow = AuthOverlayFlow.NONE }
                )
            }

            layer == "auth_${AuthOverlayFlow.VERIFY_FOR_RESET_TOTP.name}" -> {
                UnlockAuthScreen(
                    uiState = uiState,
                    title = "Reset Kunci TOTP",
                    subtitle = "Verifikasi pemilik untuk membuat QR Code TOTP baru.",
                    onVerifyPrimary = viewModel::verifyPrimaryUnlock,
                    onVerifyTotp = viewModel::verifyTotpUnlock,
                    onAuthenticated = {
                        viewModel.regenerateTotpKey()
                        Toast.makeText(context, "QR TOTP baru siap dipindai", Toast.LENGTH_SHORT).show()
                        authFlow = AuthOverlayFlow.NONE
                    },
                    onCancel = { authFlow = AuthOverlayFlow.NONE }
                )
            }

            layer == "restricted_launcher" -> {
                RestrictedLauncherScreen(
                    uiState = uiState,
                    onRequestExitMode = { authFlow = AuthOverlayFlow.EXIT_RESTRICTED_MODE },
                    onCheckExpiry = viewModel::refreshSystemStatus
                )
            }

            else -> {
                OwnerAdaptiveShell(
                    uiState = uiState,
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    viewModel = viewModel,
                    onRequestChangeCredential = { authFlow = AuthOverlayFlow.VERIFY_FOR_CHANGE_CREDENTIAL },
                    onRequestResetTotp = { authFlow = AuthOverlayFlow.VERIFY_FOR_RESET_TOTP }
                )
            }
        }
    }
}

@Composable
private fun OwnerAdaptiveShell(
    uiState: VaultUiState,
    selectedTab: OwnerTab,
    onSelectTab: (OwnerTab) -> Unit,
    viewModel: VaultViewModel,
    onRequestChangeCredential: () -> Unit,
    onRequestResetTotp: () -> Unit
) {
    VaultAtmosphereBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = VaultSurfaceLow.copy(alpha = 0.94f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        OwnerTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VaultEmeraldBright,
                                    selectedTextColor = VaultEmeraldBright,
                                    indicatorColor = VaultEmerald.copy(alpha = 0.16f),
                                    unselectedIconColor = VaultTextSecondary,
                                    unselectedTextColor = VaultTextSecondary
                                )
                            )
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        OwnerTabContent(
                            selectedTab = selectedTab,
                            uiState = uiState,
                            viewModel = viewModel,
                            onSelectTab = onSelectTab,
                            onRequestChangeCredential = onRequestChangeCredential,
                            onRequestResetTotp = onRequestResetTotp,
                            contentPadding = innerPadding
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        NavigationBar(
                            containerColor = VaultSurfaceLow.copy(alpha = 0.96f),
                            tonalElevation = 0.dp
                        ) {
                            OwnerTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_${tab.route}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = VaultEmeraldBright,
                                        selectedTextColor = VaultEmeraldBright,
                                        indicatorColor = VaultEmerald.copy(alpha = 0.18f),
                                        unselectedIconColor = VaultTextSecondary,
                                        unselectedTextColor = VaultTextSecondary
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    OwnerTabContent(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onSelectTab = onSelectTab,
                        onRequestChangeCredential = onRequestChangeCredential,
                        onRequestResetTotp = onRequestResetTotp,
                        contentPadding = innerPadding
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerTabContent(
    selectedTab: OwnerTab,
    uiState: VaultUiState,
    viewModel: VaultViewModel,
    onSelectTab: (OwnerTab) -> Unit,
    onRequestChangeCredential: () -> Unit,
    onRequestResetTotp: () -> Unit,
    contentPadding: androidx.compose.foundation.layout.PaddingValues
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "ownerTabContent"
        ) { tab ->
            when (tab) {
                OwnerTab.DASHBOARD -> DashboardScreen(
                    uiState = uiState,
                    onSelectProfile = viewModel::selectProfile,
                    onSelectDuration = viewModel::selectDuration,
                    onCreateProfile = viewModel::createCustomProfile,
                    onUpdateProfile = viewModel::updateCustomProfile,
                    onDeleteProfile = viewModel::deleteCustomProfile,
                    onActivateRestrictedMode = viewModel::activateRestrictedMode,
                    onNavigateToApps = { onSelectTab(OwnerTab.APPS) },
                    onNavigateToSecurity = { onSelectTab(OwnerTab.SECURITY) },
                    onDismissStatusBanner = viewModel::clearStatusBanner,
                    onDismissRestoreLauncherPrompt = viewModel::dismissRestoreLauncherPrompt,
                    onRefreshPermissions = viewModel::refreshSystemStatus,
                    contentPadding = contentPadding
                )

                OwnerTab.APPS -> AppsWhitelistScreen(
                    uiState = uiState,
                    onSelectProfile = viewModel::selectProfile,
                    onToggleApp = viewModel::toggleAppInSelectedProfile,
                    onCreateProfile = viewModel::createCustomProfile,
                    onUpdateProfile = viewModel::updateCustomProfile,
                    onDeleteProfile = viewModel::deleteCustomProfile,
                    onReloadApps = viewModel::reloadInstalledApps,
                    contentPadding = contentPadding
                )

                OwnerTab.LOGS -> ActivityLogScreen(
                    uiState = uiState,
                    onClearLogs = viewModel::clearSecurityLogs,
                    contentPadding = contentPadding
                )

                OwnerTab.SECURITY -> SecuritySettingsScreen(
                    uiState = uiState,
                    onSetBiometricEnabled = viewModel::setBiometricEnabled,
                    onVerifyTotp = viewModel::verifyAndSealTotp,
                    onRequestChangeCredential = onRequestChangeCredential,
                    onRequestResetTotp = onRequestResetTotp,
                    onRefreshPermissions = viewModel::refreshSystemStatus,
                    contentPadding = contentPadding
                )
            }
        }
    }
}
