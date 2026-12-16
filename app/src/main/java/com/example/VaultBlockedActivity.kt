package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.service.VaultServiceBus
import com.example.service.VaultServiceEvent
import com.example.service.VaultWatchdogService
import com.example.ui.components.VaultAtmosphereBackground
import com.example.ui.components.VaultGlassCard
import com.example.ui.components.VaultOrbitalShield
import com.example.ui.components.VaultPrimaryButton
import com.example.ui.components.VaultStatusBadge
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultBorderGlow
import com.example.ui.theme.VaultModeTheme
import com.example.ui.theme.VaultRose
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary

/**
 * Full-screen eviction Activity launched immediately by VaultWatchdogService whenever an
 * unauthorized package (especially com.android.settings, which hides TYPE_APPLICATION_OVERLAY
 * on Android 12+ via HIDE_NON_SYSTEM_OVERLAY_WINDOWS) enters the foreground.
 */
class VaultBlockedActivity : ComponentActivity() {

    private var blockedLabel by mutableStateOf("Aplikasi Tidak Diizinkan")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        suppressTransitions()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        blockedLabel = intent.getStringExtra(EXTRA_BLOCKED_LABEL)
            ?.takeIf { it.isNotBlank() } ?: "Aplikasi Tidak Diizinkan"

        setContent {
            VaultModeTheme {
                BlockedEvictionContent(
                    blockedAppLabel = blockedLabel,
                    onReturnToVault = {
                        navigateToMain(openUnlock = false)
                    },
                    onOpenOwnerUnlock = {
                        navigateToMain(openUnlock = true)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        blockedLabel = intent.getStringExtra(EXTRA_BLOCKED_LABEL)
            ?.takeIf { it.isNotBlank() } ?: blockedLabel
    }

    private fun navigateToMain(openUnlock: Boolean) {
        if (openUnlock) {
            VaultServiceBus.emit(VaultServiceEvent.RequestOwnerUnlock)
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
            putExtra(VaultWatchdogService.EXTRA_OPEN_UNLOCK, openUnlock)
        }
        startActivity(intent)
        finish()
        suppressTransitions()
    }

    private fun suppressTransitions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    companion object {
        const val EXTRA_BLOCKED_LABEL = "extra_blocked_label"
    }
}

@Composable
private fun BlockedEvictionContent(
    blockedAppLabel: String,
    onReturnToVault: () -> Unit,
    onOpenOwnerUnlock: () -> Unit
) {
    // Absorb hardware/gesture Back press so borrower cannot return into Settings
    BackHandler(enabled = true) {
        onReturnToVault()
    }

    VaultAtmosphereBackground(isRestrictedAccent = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VaultGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = VaultAmber.copy(alpha = 0.85f),
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(26.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VaultOrbitalShield(
                        accentColor = VaultRose,
                        isActivePulse = true,
                        icon = Icons.Rounded.Block,
                        size = 104.dp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    VaultStatusBadge(
                        label = "VAULTMODE WATCHDOG",
                        color = VaultAmber,
                        isPulsing = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Akses Diblokir",
                        style = MaterialTheme.typography.headlineLarge,
                        color = VaultTextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "\"$blockedAppLabel\" tidak diizinkan selama Mode Terbatas aktif. Semua akses ke pengaturan sistem dan aplikasi di luar whitelist dikunci oleh pemilik.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VaultTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    VaultPrimaryButton(
                        text = "Kembali ke VaultMode",
                        icon = Icons.Rounded.Home,
                        onClick = onReturnToVault,
                        testTag = "blocked_return_vault_button",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onOpenOwnerUnlock,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, VaultBorderGlow),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VaultTextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("blocked_unlock_owner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = VaultAmber
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 5.dp))
                        Text(
                            text = "Buka Kunci Pemilik",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
