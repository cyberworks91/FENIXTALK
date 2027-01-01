package com.example.ui.components

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberDeep
import com.example.ui.theme.SignalAmberLight
import com.example.ui.theme.SignalLiveRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

/**
 * Compact bottom composer exclusively for direct 1-on-1 chats inside "Personas":
 * - Rounded chat input with inline Attach paperclip button (Foto, Imágenes, Documentos, Archivos)
 * - Right circular button: icon-only Mic button (no "PTT" text) that morphs into Send when typing
 */
@Composable
fun DirectChatComposer(
    value: String,
    placeholderText: String,
    accentColor: Color,
    isTransmitting: Boolean,
    isSavingAudio: Boolean,
    holdToTalkMode: Boolean,
    onValueChange: (String) -> Unit,
    onAttachClick: () -> Unit,
    onEmojiClick: (() -> Unit)? = null,
    onSendClick: () -> Unit,
    onStartTransmission: () -> Unit,
    onStopTransmission: () -> Unit,
    applyNavigationBarInsets: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hasText = value.isNotBlank()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBg.copy(alpha = 0.96f))
            .then(
                if (applyNavigationBarInsets) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholderText,
                    color = TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                IconButton(
                    onClick = onAttachClick,
                    modifier = Modifier.testTag("direct_attach_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AttachFile,
                        contentDescription = "Adjuntar",
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            trailingIcon = if (onEmojiClick != null) {
                {
                    IconButton(
                        onClick = onEmojiClick,
                        modifier = Modifier.testTag("direct_emoji_sticker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEmotions,
                            contentDescription = "Emojis y stickers",
                            tint = SignalAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else null,
            maxLines = 4,
            shape = RoundedCornerShape(26.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = HairlineBorder,
                focusedContainerColor = AnodizedSurface,
                unfocusedContainerColor = AnodizedSurface,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = SignalAmber
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("room_chat_input")
        )

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(56.dp)
        ) {
            AnimatedContent(
                targetState = hasText,
                transitionSpec = {
                    (fadeIn(tween(140)) + scaleIn(initialScale = 0.8f, animationSpec = tween(140))) togetherWith
                        (fadeOut(tween(110)) + scaleOut(targetScale = 0.8f, animationSpec = tween(110)))
                },
                label = "direct_composer_action_swap"
            ) { showSend ->
                if (showSend) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .shadow(elevation = 6.dp, shape = CircleShape, ambientColor = RadioEmerald, spotColor = RadioEmerald)
                            .clip(CircleShape)
                            .background(RadioEmerald)
                            .clickable(role = Role.Button, onClick = onSendClick)
                            .testTag("room_chat_send")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Enviar mensaje",
                            tint = ObsidianBg,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    val ringColor by animateColorAsState(
                        targetValue = when {
                            isTransmitting && isSavingAudio -> SignalAmber
                            isTransmitting -> SignalLiveRed
                            else -> SignalAmber
                        },
                        animationSpec = tween(220),
                        label = "direct_mic_ring"
                    )
                    val micScale by animateFloatAsState(
                        targetValue = if (isTransmitting) 0.92f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "direct_mic_scale"
                    )
                    val micBrush = when {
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
                        modifier = Modifier.size(56.dp)
                    ) {
                        if (isTransmitting) {
                            val pulse = rememberInfiniteTransition(label = "direct_mic_pulse")
                            val pulseScale by pulse.animateFloat(
                                initialValue = 1f,
                                targetValue = 1.24f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "direct_pulse_scale"
                            )
                            val pulseAlpha by pulse.animateFloat(
                                initialValue = 0.5f,
                                targetValue = 0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "direct_pulse_alpha"
                            )
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .scale(pulseScale)
                                    .clip(CircleShape)
                                    .background(ringColor.copy(alpha = pulseAlpha))
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .scale(micScale)
                                .shadow(
                                    elevation = if (isTransmitting) 12.dp else 6.dp,
                                    shape = CircleShape,
                                    ambientColor = ringColor,
                                    spotColor = ringColor
                                )
                                .clip(CircleShape)
                                .background(micBrush)
                                .border(
                                    width = 1.5.dp,
                                    color = if (isTransmitting) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .testTag("direct_mic_button")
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
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
