package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelHighest
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberDeep
import com.example.ui.theme.SignalAmberLight
import com.example.ui.theme.SignalLiveRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Inside Channel / Person Chat bottom dock:
 * - Left: Chat (switches between live Radio deck and Chat message timeline)
 * - Center: Large circular PTT Microphone button (live transmission; saves only when "Guardar audios" is enabled)
 * - Right: Adjuntar (attach photos or documents)
 */
@Composable
fun BottomPttDock(
    isTransmitting: Boolean,
    isSavingAudio: Boolean,
    isChatModeActive: Boolean,
    holdToTalkMode: Boolean,
    messageCount: Int,
    onChatClick: () -> Unit,
    onAttachClick: () -> Unit,
    onStartTransmission: () -> Unit,
    onStopTransmission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val pulseTransition = rememberInfiniteTransition(label = "ptt_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    val buttonScale by animateFloatAsState(
        targetValue = if (isTransmitting) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "ptt_scale"
    )

    val ringColor by animateColorAsState(
        targetValue = when {
            isTransmitting && isSavingAudio -> SignalAmber
            isTransmitting -> SignalLiveRed
            else -> SignalAmber
        },
        animationSpec = tween(220),
        label = "ring_color"
    )

    // Smaller, less intrusive microphone button while in channel Chat mode
    val dockHeight by animateDpAsState(
        targetValue = if (isChatModeActive) 62.dp else 74.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dock_height"
    )
    val micStageSize by animateDpAsState(
        targetValue = if (isChatModeActive) 82.dp else 120.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mic_stage_size"
    )
    val micInnerSize by animateDpAsState(
        targetValue = if (isChatModeActive) 62.dp else 92.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mic_inner_size"
    )
    val micHousingSize by animateDpAsState(
        targetValue = if (isChatModeActive) 72.dp else 106.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mic_housing_size"
    )
    val micIconSize by animateDpAsState(
        targetValue = if (isChatModeActive) 28.dp else 42.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mic_icon_size"
    )
    val micOffsetY by animateDpAsState(
        targetValue = if (isChatModeActive) (-4).dp else (-12).dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mic_offset_y"
    )
    val centerSpacerSize by animateDpAsState(
        targetValue = if (isChatModeActive) 74.dp else 104.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "center_spacer_size"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.92f), ObsidianBg)
                )
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dockHeight)
                    .align(Alignment.BottomCenter),
                shape = RoundedCornerShape(30.dp),
                color = AnodizedSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Button: Chat (or Radio when inside Chat view)
                    DockActionButton(
                        icon = if (isChatModeActive) Icons.Rounded.Radio else Icons.Rounded.ChatBubble,
                        label = stringResource(if (isChatModeActive) R.string.action_radio else R.string.action_chat),
                        badgeCount = if (isChatModeActive) 0 else messageCount,
                        highlighted = isChatModeActive,
                        accent = RadioEmerald,
                        testTag = "dock_chat_button",
                        onClick = onChatClick
                    )

                    Spacer(modifier = Modifier.size(centerSpacerSize))

                    // Right Button: Adjuntar
                    DockActionButton(
                        icon = Icons.Rounded.AttachFile,
                        label = stringResource(R.string.action_attach),
                        badgeCount = 0,
                        highlighted = false,
                        accent = SignalAmberLight,
                        testTag = "dock_attach_button",
                        onClick = onAttachClick
                    )
                }
            }

            // Elevated Circular Microphone Button (compact in Chat mode, large in Radio mode)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = micOffsetY)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(micStageSize)
                ) {
                    if (isTransmitting) {
                        Box(
                            modifier = Modifier
                                .size(micInnerSize + 4.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(ringColor.copy(alpha = pulseAlpha))
                        )
                        Box(
                            modifier = Modifier
                                .size(micHousingSize + 2.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = ringColor.copy(alpha = 0.6f),
                                    shape = CircleShape
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(micHousingSize)
                                .clip(CircleShape)
                                .background(PanelElevated)
                                .border(1.5.dp, HairlineBorder, CircleShape)
                        )
                    }

                    val gradientBrush = when {
                        isTransmitting && isSavingAudio -> Brush.radialGradient(
                            colors = listOf(SignalAmberLight, SignalAmber, SignalAmberDeep)
                        )
                        isTransmitting -> Brush.radialGradient(
                            colors = listOf(Color(0xFFFF6961), SignalLiveRed, Color(0xFFB31B12))
                        )
                        else -> Brush.radialGradient(
                            colors = listOf(SignalAmberLight, SignalAmber, SignalAmberDeep)
                        )
                    }

                    val micDescription = if (isTransmitting) {
                        stringResource(R.string.action_mic_stop)
                    } else if (holdToTalkMode) {
                        stringResource(R.string.action_mic_hold)
                    } else {
                        stringResource(R.string.action_mic_tap)
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(micInnerSize)
                            .scale(buttonScale)
                            .shadow(
                                elevation = if (isTransmitting) 18.dp else 12.dp,
                                shape = CircleShape,
                                ambientColor = ringColor,
                                spotColor = ringColor
                            )
                            .clip(CircleShape)
                            .background(gradientBrush)
                            .border(
                                width = 2.dp,
                                color = if (isTransmitting) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                            .testTag("ptt_mic_button")
                            .semantics { contentDescription = micDescription }
                            .pointerInput(holdToTalkMode, isTransmitting) {
                                detectTapGestures(
                                    onPress = {
                                        if (holdToTalkMode) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onStartTransmission()
                                            tryAwaitRelease()
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStopTransmission()
                                        }
                                    },
                                    onTap = {
                                        if (!holdToTalkMode) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (isTransmitting) onStopTransmission() else onStartTransmission()
                                        }
                                    }
                                )
                            }
                    ) {
                        Icon(
                            imageVector = if (isTransmitting) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = micDescription,
                            tint = ObsidianBg,
                            modifier = Modifier.size(micIconSize)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    highlighted: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = accent),
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (highlighted) accent.copy(alpha = 0.22f) else PanelHighest)
                    .border(
                        width = if (highlighted) 1.dp else 0.dp,
                        color = if (highlighted) accent.copy(alpha = 0.6f) else Color.Transparent,
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (highlighted) accent else TextPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
            if (badgeCount > 0) {
                val badgeText = if (badgeCount > 99) "99+" else badgeCount.toString()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-4).dp)
                        .clip(CircleShape)
                        .background(accent)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ObsidianBg
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlighted) accent else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
