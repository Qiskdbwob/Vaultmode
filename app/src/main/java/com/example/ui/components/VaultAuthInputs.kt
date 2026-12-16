package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VaultBorderGlow
import com.example.ui.theme.VaultBorderSubtle
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultRose
import com.example.ui.theme.VaultSlateHigh
import com.example.ui.theme.VaultSlateNavy
import com.example.ui.theme.VaultSurfaceLow
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Tactile hardware-style PIN pad with crisp indicators, damped error shake, and responsive keys.
 */
@Composable
fun VaultPinPad(
    pin: String,
    maxLength: Int = 6,
    minLengthToSubmit: Int = 4,
    showSubmitButton: Boolean = true,
    errorTrigger: Int = 0,
    enabled: Boolean = true,
    onDigitPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(errorTrigger) {
        if (errorTrigger > 0) {
            listOf(-16f, 16f, -12f, 12f, -6f, 6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(42))
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until maxLength) {
                val filled = i < pin.length
                val orbScale by animateFloatAsState(
                    targetValue = if (filled) 1.18f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "pinOrbScale$i"
                )
                val orbColor by animateColorAsState(
                    targetValue = when {
                        !enabled -> VaultRose.copy(alpha = 0.4f)
                        filled -> VaultEmerald
                        else -> Color.Transparent
                    },
                    animationSpec = tween(150),
                    label = "pinOrbColor$i"
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .scale(orbScale)
                        .clip(CircleShape)
                        .background(orbColor)
                        .border(
                            width = 1.5.dp,
                            color = if (filled) VaultEmeraldBright else VaultBorderGlow,
                            shape = CircleShape
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        Column(
            modifier = Modifier.widthIn(max = 296.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { digit ->
                        PinKeyButton(
                            label = digit,
                            enabled = enabled && pin.length < maxLength,
                            testTag = "pin_key_$digit",
                            onClick = { onDigitPress(digit) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PinIconKeyButton(
                    enabled = enabled && pin.isNotEmpty(),
                    contentDescription = "Hapus digit",
                    testTag = "pin_key_backspace",
                    onClick = onBackspace
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Hapus",
                        tint = if (pin.isNotEmpty() && enabled) VaultTextPrimary else VaultTextSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                PinKeyButton(
                    label = "0",
                    enabled = enabled && pin.length < maxLength,
                    testTag = "pin_key_0",
                    onClick = { onDigitPress("0") }
                )

                if (showSubmitButton) {
                    val canSubmit = enabled && pin.length >= minLengthToSubmit
                    PinIconKeyButton(
                        enabled = canSubmit,
                        containerColor = if (canSubmit) VaultEmerald else VaultSurfaceLow,
                        borderColor = if (canSubmit) VaultEmerald else VaultBorderSubtle,
                        contentDescription = "Konfirmasi PIN",
                        testTag = "pin_key_submit",
                        onClick = onSubmit
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Konfirmasi",
                            tint = if (canSubmit) VaultObsidian else VaultTextSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(23.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(66.dp))
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.91f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "keyScale$label"
    )

    Box(
        modifier = Modifier
            .testTag(testTag)
            .size(66.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(if (isPressed) VaultSlateHigh else VaultSurfaceLow)
            .border(
                width = 1.dp,
                color = if (isPressed) VaultBorderGlow else VaultBorderSubtle,
                shape = CircleShape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true, color = Color.White.copy(alpha = 0.14f))
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 24.sp,
            color = if (enabled) VaultTextPrimary else VaultTextSecondary.copy(alpha = 0.35f)
        )
    }
}

@Composable
private fun PinIconKeyButton(
    enabled: Boolean,
    contentDescription: String,
    testTag: String,
    containerColor: Color = VaultSurfaceLow,
    borderColor: Color = VaultBorderSubtle,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.91f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "iconKeyScale"
    )

    Box(
        modifier = Modifier
            .testTag(testTag)
            .size(66.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true)
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        iconContent()
    }
}

/**
 * Rock-solid 3x3 Pattern Lock Canvas:
 *  - Uses rememberUpdatedState so confirmation callbacks NEVER read stale closures.
 *  - Uses awaitEachGesture + awaitFirstDown to consume vertical drags immediately so parent
 *    scrollable columns can NEVER steal vertical pattern strokes.
 *  - Shares an exact 1:1 padded coordinate space between pointerInput and Canvas.
 */
@Composable
fun VaultPatternPad(
    enabled: Boolean = true,
    isError: Boolean = false,
    errorTrigger: Int = 0,
    onPatternCompleted: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentOnPatternCompleted by rememberUpdatedState(onPatternCompleted)
    val selectedNodes = remember { mutableStateListOf<Int>() }
    var currentPointer by remember { mutableStateOf<Offset?>(null) }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(errorTrigger) {
        if (errorTrigger > 0) {
            listOf(-16f, 16f, -12f, 12f, -6f, 6f, 0f).forEach {
                shakeOffset.animateTo(it, tween(40))
            }
            selectedNodes.clear()
            currentPointer = null
        }
    }

    val lineColor by animateColorAsState(
        targetValue = if (isError) VaultRose else VaultEmerald,
        animationSpec = tween(200),
        label = "patternColor"
    )

    Box(
        modifier = modifier
            .testTag("pattern_lock_pad")
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .widthIn(max = 286.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(24.dp))
            .background(VaultSurfaceLow)
            .border(
                width = 1.dp,
                color = if (isError) VaultRose.copy(alpha = 0.65f) else VaultBorderSubtle,
                shape = RoundedCornerShape(24.dp)
            )
            .padding(18.dp)
    ) {
        // Pointer input shares the exact 1:1 coordinate space of Canvas (inside padding!)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()

                        selectedNodes.clear()
                        currentPointer = down.position
                        val firstHit = findHitNode(down.position, size.width.toFloat(), size.height.toFloat())
                        if (firstHit != null) {
                            selectedNodes.add(firstHit)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }

                        var pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                                ?: break

                            if (!change.pressed) {
                                change.consume()
                                break
                            }

                            change.consume()
                            val pos = change.position
                            currentPointer = pos

                            val hit = findHitNode(pos, size.width.toFloat(), size.height.toFloat())
                            if (hit != null && hit !in selectedNodes) {
                                if (selectedNodes.isNotEmpty()) {
                                    val prev = selectedNodes.last()
                                    val mid = intermediateNode(prev, hit)
                                    if (mid != null && mid !in selectedNodes) {
                                        selectedNodes.add(mid)
                                    }
                                }
                                selectedNodes.add(hit)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }

                        currentPointer = null
                        if (selectedNodes.isNotEmpty()) {
                            val patternStr = selectedNodes.joinToString("-")
                            selectedNodes.clear()
                            currentOnPatternCompleted(patternStr)
                        }
                    }
                }
        ) {
            val centers = (0..8).map { idx -> nodeCenter(idx, size.width, size.height) }

            if (selectedNodes.isNotEmpty()) {
                val path = Path().apply {
                    val first = centers[selectedNodes.first()]
                    moveTo(first.x, first.y)
                    for (i in 1 until selectedNodes.size) {
                        val pt = centers[selectedNodes[i]]
                        lineTo(pt.x, pt.y)
                    }
                    currentPointer?.let { ptr ->
                        lineTo(
                            ptr.x.coerceIn(0f, size.width),
                            ptr.y.coerceIn(0f, size.height)
                        )
                    }
                }
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(
                        width = 5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            centers.forEachIndexed { idx, center ->
                val active = idx in selectedNodes
                if (active) {
                    drawCircle(
                        color = lineColor.copy(alpha = 0.16f),
                        radius = 23.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 12.dp.toPx(),
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 6.5.dp.toPx(),
                        center = center
                    )
                } else {
                    drawCircle(
                        color = VaultSlateNavy,
                        radius = 14.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = VaultBorderGlow,
                        radius = 4.5.dp.toPx(),
                        center = center
                    )
                }
            }
        }
    }
}

private fun nodeCenter(index: Int, width: Float, height: Float): Offset {
    val row = index / 3
    val col = index % 3
    val stepX = width / 3f
    val stepY = height / 3f
    return Offset(stepX * col + stepX / 2f, stepY * row + stepY / 2f)
}

private fun findHitNode(pointer: Offset, width: Float, height: Float): Int? {
    val hitRadius = (width / 3f) * 0.40f
    for (i in 0..8) {
        val c = nodeCenter(i, width, height)
        if (hypot(pointer.x - c.x, pointer.y - c.y) <= hitRadius) {
            return i
        }
    }
    return null
}

private fun intermediateNode(a: Int, b: Int): Int? {
    val r1 = a / 3
    val c1 = a % 3
    val r2 = b / 3
    val c2 = b % 3
    return if ((r1 + r2) % 2 == 0 && (c1 + c2) % 2 == 0) {
        ((r1 + r2) / 2) * 3 + ((c1 + c2) / 2)
    } else {
        null
    }
}

/**
 * 6-digit Monospace TOTP visual display slots.
 */
@Composable
fun TotpDigitBoxes(
    code: String,
    isError: Boolean = false,
    errorTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(errorTrigger) {
        if (errorTrigger > 0) {
            listOf(-16f, 16f, -12f, 12f, -6f, 6f, 0f).forEach {
                shakeOffset.animateTo(it, tween(42))
            }
        }
    }

    Row(
        modifier = modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 6) {
            val char = code.getOrNull(i)?.toString() ?: ""
            val isCurrent = i == code.length
            val borderColor by animateColorAsState(
                targetValue = when {
                    isError -> VaultRose
                    char.isNotEmpty() -> VaultEmerald
                    isCurrent -> VaultEmeraldBright
                    else -> VaultBorderSubtle
                },
                animationSpec = tween(160),
                label = "totpSlot$i"
            )
            Box(
                modifier = Modifier
                    .size(width = 45.dp, height = 54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VaultSurfaceLow)
                    .border(
                        width = if (isCurrent || char.isNotEmpty()) 1.5.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = char,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    color = VaultTextPrimary
                )
            }
        }
    }
}
