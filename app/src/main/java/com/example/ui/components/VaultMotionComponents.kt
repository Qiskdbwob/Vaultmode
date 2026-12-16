package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.security.QrMatrix
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultBorderGlow
import com.example.ui.theme.VaultBorderSubtle
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultMidnight
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultRose
import com.example.ui.theme.VaultSlateHigh
import com.example.ui.theme.VaultSlateNavy
import com.example.ui.theme.VaultSurfaceLow
import com.example.ui.theme.VaultTextMuted

/**
 * Calm matte charcoal-slate architectural canvas with whisper-subtle top depth.
 * Intentionally avoids loud neon radial blobs for a crisp hardware-grade feel.
 */
@Composable
fun VaultAtmosphereBackground(
    isRestrictedAccent: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val topTint by animateColorAsState(
        targetValue = if (isRestrictedAccent) VaultAmber.copy(alpha = 0.055f) else VaultSlateNavy.copy(alpha = 0.28f),
        animationSpec = tween(500),
        label = "canvasTint"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VaultMidnight)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topTint, Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.34f
                    )
                )
            },
        content = content
    )
}

/**
 * Refined, restrained precision shield monogram (replaces loud spinning radar circles).
 */
@Composable
fun VaultOrbitalShield(
    accentColor: Color = VaultEmerald,
    isActivePulse: Boolean = false,
    icon: ImageVector = Icons.Rounded.Shield,
    size: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    val animatedColor by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(350),
        label = "markAccent"
    )
    val infinite = rememberInfiniteTransition(label = "subtlePulse")
    val ringAlpha by infinite.animateFloat(
        initialValue = if (isActivePulse) 0.12f else 0.16f,
        targetValue = if (isActivePulse) 0.34f else 0.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringAlpha"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(VaultSurfaceLow)
            .border(1.dp, animatedColor.copy(alpha = ringAlpha + 0.15f), RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.72f)
                .clip(RoundedCornerShape(size * 0.20f))
                .background(animatedColor.copy(alpha = 0.11f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "VaultMode",
                tint = animatedColor,
                modifier = Modifier.size(size * 0.38f)
            )
        }
    }
}

/**
 * Matte elevated surface container with crisp 1dp hairline border and subtle press depth.
 */
@Composable
fun VaultGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = VaultBorderSubtle,
    containerColor: Color = VaultSurfaceLow,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "surfacePressScale"
    )

    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .scale(scale)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(color = Color.White.copy(alpha = 0.08f)),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun VaultHairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = VaultBorderSubtle
    )
}

/**
 * Tactile solid high-contrast CTA button with spring press depth and haptic feedback.
 */
@Composable
fun VaultPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    accentStart: Color = VaultEmerald,
    accentEnd: Color = VaultEmerald,
    contentColor: Color = VaultObsidian,
    testTag: String? = null
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "primaryBtnScale"
    )

    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .scale(scale)
            .height(54.dp)
            .clip(shape)
            .background(if (enabled) accentStart else VaultSlateNavy)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.Black.copy(alpha = 0.16f))
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else VaultTextMuted,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(9.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) contentColor else VaultTextMuted
            )
        }
    }
}

@Composable
fun VaultStatusBadge(
    label: String,
    color: Color,
    isPulsing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "badgeDot")
    val alpha by infinite.animateFloat(
        initialValue = if (isPulsing) 0.35f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badgeDotAlpha"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.11f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = alpha))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}

@Composable
fun AppIconAvatar(
    drawable: Drawable?,
    contentDescription: String,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(drawable) {
        drawable?.let { d ->
            runCatching {
                if (d is BitmapDrawable && d.bitmap != null) {
                    d.bitmap.asImageBitmap()
                } else {
                    val w = d.intrinsicWidth.takeIf { it > 0 } ?: 96
                    val h = d.intrinsicHeight.takeIf { it > 0 } ?: 96
                    val bmp = Bitmap.createBitmap(w.coerceAtMost(144), h.coerceAtMost(144), Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    d.setBounds(0, 0, canvas.width, canvas.height)
                    d.draw(canvas)
                    bmp.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(VaultSlateNavy),
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape(9.dp))
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = VaultEmeraldBright,
                modifier = Modifier.size(size * 0.5f)
            )
        }
    }
}

@Composable
fun QrCodeCard(
    matrix: QrMatrix?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(212.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, VaultBorderGlow)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (matrix != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .aspectRatio(1f)
                ) {
                    val cellSize = size.minDimension / matrix.size.toFloat()
                    val corner = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)
                    for (y in 0 until matrix.size) {
                        for (x in 0 until matrix.size) {
                            if (matrix.get(x, y)) {
                                drawRoundRect(
                                    color = VaultObsidian,
                                    topLeft = Offset(x * cellSize, y * cellSize),
                                    size = Size(cellSize * 0.96f, cellSize * 0.96f),
                                    cornerRadius = corner
                                )
                            }
                        }
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = "QR tidak tersedia",
                    tint = VaultSlateHigh,
                    modifier = Modifier.size(44.dp)
                )
            }
        }
    }
}

val ALL_TEMPLATE_ICON_KEYS = listOf(
    "gaming", "video", "kids", "work", "study", "camera", "music", "guest"
)

fun profileIconFor(iconKey: String): ImageVector = when (iconKey) {
    "gaming" -> Icons.Rounded.SportsEsports
    "video" -> Icons.Rounded.PlayCircle
    "kids" -> Icons.Rounded.ChildCare
    "work" -> Icons.Rounded.WorkOutline
    "study" -> Icons.Rounded.School
    "camera" -> Icons.Rounded.PhotoCamera
    "music" -> Icons.Rounded.MusicNote
    "lock" -> Icons.Rounded.Lock
    else -> Icons.Rounded.PersonOutline
}

fun profileTintFor(iconKey: String): Color = when (iconKey) {
    "gaming" -> VaultEmeraldBright
    "video" -> VaultCyan
    "kids" -> VaultAmber
    "work" -> Color(0xFFA78BFA)
    "study" -> Color(0xFF60A5FA)
    "camera" -> Color(0xFFF472B6)
    "music" -> Color(0xFFFB923C)
    else -> VaultEmerald
}
