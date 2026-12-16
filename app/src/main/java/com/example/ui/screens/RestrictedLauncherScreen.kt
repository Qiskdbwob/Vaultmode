package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.InstalledAppInfo
import com.example.system.InstalledAppsProvider
import com.example.ui.VaultUiState
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.VaultAtmosphereBackground
import com.example.ui.components.VaultHairlineDivider
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultBorderGlow
import com.example.ui.theme.VaultBorderSubtle
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultSurfaceLow
import com.example.ui.theme.VaultTextMuted
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RestrictedLauncherScreen(
    uiState: VaultUiState,
    onRequestExitMode: () -> Unit,
    onCheckExpiry: () -> Unit
) {
    BackHandler(enabled = true) {
        // Absorbed while in Restricted Mode
    }

    val context = LocalContext.current
    val session = uiState.sessionState
    val whitelistedApps = uiState.whitelistedInstalledApps

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(session.sessionExpiresAtMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            if (session.sessionExpiresAtMs > 0L && nowMs >= session.sessionExpiresAtMs) {
                onCheckExpiry()
                break
            }
            delay(1000L)
        }
    }

    val clockText = remember(nowMs / 1000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs))
    }
    val dateText = remember(nowMs / 60_000L) {
        SimpleDateFormat("EEEE, d MMM", Locale("id", "ID")).format(Date(nowMs))
    }
    val remainingText = remember(nowMs, session.sessionExpiresAtMs) {
        if (session.sessionExpiresAtMs <= 0L) {
            "Tanpa Batas"
        } else {
            val diffSec = ((session.sessionExpiresAtMs - nowMs).coerceAtLeast(0L)) / 1000L
            val h = diffSec / 3600
            val m = (diffSec % 3600) / 60
            val s = diffSec % 60
            String.format("%02d:%02d:%02d", h, m, s)
        }
    }

    VaultAtmosphereBackground(isRestrictedAccent = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            // Serene Focus Launcher Header: Large Digital Clock + Active Mode Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp, lineHeight = 48.sp),
                        color = VaultTextPrimary
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(VaultAmber.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(VaultAmber)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = session.activeProfileName.ifBlank { "Mode Terbatas" },
                            style = MaterialTheme.typography.labelMedium,
                            color = VaultAmber
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = VaultTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = remainingText,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = VaultTextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            VaultHairlineDivider()
            Spacer(modifier = Modifier.height(18.dp))

            // Whitelisted Apps Minimalist Grid
            if (whitelistedApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = VaultTextMuted, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Tidak ada aplikasi terdaftar.", style = MaterialTheme.typography.bodyMedium, color = VaultTextSecondary)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 92.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    items(whitelistedApps, key = { it.packageName }) { app ->
                        MinimalLauncherAppTile(
                            app = app,
                            onClick = {
                                val launched = InstalledAppsProvider.launchApp(context, app.packageName)
                                if (!launched) {
                                    Toast.makeText(context, "Tidak dapat membuka ${app.label}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Grounded Minimalist Bottom Exit Dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("exit_restricted_mode_button")
                    .clip(RoundedCornerShape(14.dp))
                    .background(VaultSurfaceLow)
                    .border(1.dp, VaultBorderGlow, RoundedCornerShape(14.dp))
                    .clickable(onClick = onRequestExitMode),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = VaultEmeraldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = "Keluar Mode Terbatas",
                        style = MaterialTheme.typography.labelLarge,
                        color = VaultTextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalLauncherAppTile(
    app: InstalledAppInfo,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "launcherTileScale"
    )

    Column(
        modifier = Modifier
            .testTag("launcher_app_${app.packageName}")
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White.copy(alpha = 0.1f)),
                onClick = onClick
            )
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIconAvatar(
            drawable = app.icon,
            contentDescription = app.label,
            size = 56.dp
        )
        Spacer(modifier = Modifier.height(9.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelMedium,
            color = VaultTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
