package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.repository.RadioRepository
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PrivateCyan
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlin.math.pow

/**
 * Reusable circular avatar with prominent expanding concentric wave rings
 * and radial halo whenever the user is speaking.
 */
@Composable
fun SpeakingAvatarBubble(
    name: String,
    accentColor: Color,
    isSpeaking: Boolean,
    innerSize: Dp,
    stageSize: Dp,
    icon: ImageVector?,
    monogram: String,
    showStatusDot: Boolean = true,
    isOnline: Boolean = false,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val boxModifier = if (testTag != null) {
        modifier
            .size(stageSize)
            .testTag(testTag)
    } else {
        modifier.size(stageSize)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = boxModifier
    ) {
        val innerCircleScale = if (isSpeaking) {
            val pulseTransition = rememberInfiniteTransition(label = "wave_pulse_${testTag ?: name}")
            val scale by pulseTransition.animateFloat(
                initialValue = 1.0f,
                targetValue = 1.07f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "avatar_scale"
            )
            val wavePhase by pulseTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1350, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "wave_phase"
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = (innerSize.toPx() / 2f)
                val maxRadius = (size.minDimension / 2f) - 1.5.dp.toPx()

                // Prominent radial halo directly around the speaking circle
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.45f),
                            accentColor.copy(alpha = 0.0f)
                        ),
                        center = center,
                        radius = maxRadius
                    ),
                    radius = maxRadius,
                    center = center
                )

                // 3 crisp staggered expanding voice wave rings
                for (ring in 0 until 3) {
                    val offset = ring / 3f
                    val progress = (wavePhase + offset) % 1f
                    val radius = baseRadius + (maxRadius - baseRadius) * progress
                    val alpha = ((1f - progress).pow(1.25f) * 0.95f).coerceIn(0f, 1f)
                    val strokeWidth = (3.2.dp.toPx() * (1f - progress * 0.6f)).coerceAtLeast(1.2.dp.toPx())

                    drawCircle(
                        color = accentColor.copy(alpha = alpha),
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
            scale
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = accentColor.copy(alpha = if (isOnline) 0.22f else 0.10f),
                    radius = (innerSize.toPx() / 2f) + 4.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            1.0f
        }

        // Inner circular user icon
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(innerCircleScale)
                .size(innerSize)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = if (isSpeaking) 0.32f else 0.16f))
                .border(
                    width = if (isSpeaking) 2.5.dp else 1.5.dp,
                    color = if (isSpeaking) accentColor else accentColor.copy(alpha = 0.55f),
                    shape = CircleShape
                )
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = name,
                    tint = if (isSpeaking) Color.White else accentColor,
                    modifier = Modifier.size(innerSize * 0.5f)
                )
            } else {
                Text(
                    text = monogram,
                    style = if (innerSize >= 56.dp) {
                        MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    },
                    color = if (isSpeaking) Color.White else accentColor
                )
            }
        }

        if (showStatusDot) {
            val dotOffset = (innerSize * 0.72f)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = dotOffset, start = dotOffset)
                    .size(if (innerSize >= 56.dp) 13.dp else 11.dp)
                    .clip(CircleShape)
                    .background(ObsidianBg)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSpeaking -> accentColor
                            isOnline -> accentColor.copy(alpha = 0.65f)
                            else -> HairlineBorder
                        }
                    )
            )
        }
    }
}

@Composable
fun DirectParticipantsStage(
    selfName: String,
    selfAvatarIcon: ImageVector,
    otherLabel: String,
    otherSubtitle: String,
    otherAvatarIcon: ImageVector?,
    showSaveContactButton: Boolean,
    isSelfSpeaking: Boolean,
    isOtherSpeaking: Boolean,
    isTransmitting: Boolean,
    isSavingAudio: Boolean,
    elapsedMs: Long,
    onSaveContactClick: () -> Unit,
    onCancelTransmission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selfAccent = if (isSavingAudio && isTransmitting) SignalAmber else RadioEmerald
    val otherAccent = PrivateCyan
    val anySpeaking = isSelfSpeaking || isOtherSpeaking
    val activeBridgeColor by animateColorAsState(
        targetValue = when {
            isSelfSpeaking -> selfAccent
            isOtherSpeaking -> otherAccent
            else -> HairlineBorder
        },
        animationSpec = tween(220),
        label = "direct_bridge_color"
    )

    val selfStatus = when {
        isTransmitting && isSavingAudio -> "Grabando…"
        isTransmitting -> "Hablando…"
        isSelfSpeaking -> "Reproduciendo"
        else -> "Tú"
    }
    val otherStatus = when {
        isOtherSpeaking -> "Hablando…"
        showSaveContactButton -> "No guardado"
        else -> otherSubtitle.ifBlank { "En chat" }
    }

    Surface(
        color = AnodizedSurface,
        border = BorderStroke(1.dp, if (anySpeaking) activeBridgeColor.copy(alpha = 0.4f) else HairlineBorder),
        shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("direct_participants_stage")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            activeBridgeColor.copy(alpha = if (anySpeaking) 0.10f else 0.0f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SpeakingAvatarBubble(
                        name = selfName,
                        accentColor = selfAccent,
                        isSpeaking = isSelfSpeaking,
                        innerSize = 60.dp,
                        stageSize = 96.dp,
                        icon = selfAvatarIcon,
                        monogram = selfName.take(1).uppercase(),
                        isOnline = true,
                        testTag = "direct_self_avatar"
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = selfName,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelfSpeaking) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (isSelfSpeaking) selfAccent else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = selfStatus,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelfSpeaking) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isSelfSpeaking) selfAccent else TextTertiary,
                        maxLines = 1
                    )
                }

                // Signal bridge between the two circular avatars
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .width(64.dp)
                        .padding(bottom = 26.dp)
                ) {
                    AnimatedVisibility(
                        visible = isTransmitting,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150))
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = selfAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, selfAccent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = RadioRepository.formatDurationSeconds(elapsedMs / 1000L),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = selfAccent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (!isTransmitting) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(3) { index ->
                                Box(
                                    modifier = Modifier
                                        .size(if (index == 1 && anySpeaking) 6.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(activeBridgeColor.copy(alpha = if (anySpeaking) 0.5f + (index * 0.22f) else 0.55f))
                                )
                            }
                        }
                    }

                    if (isTransmitting) {
                        IconButton(
                            onClick = onCancelTransmission,
                            modifier = Modifier.testTag("cancel_tx_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancelar transmisión",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SpeakingAvatarBubble(
                        name = otherLabel,
                        accentColor = otherAccent,
                        isSpeaking = isOtherSpeaking,
                        innerSize = 60.dp,
                        stageSize = 96.dp,
                        icon = otherAvatarIcon,
                        monogram = otherLabel.take(1).uppercase(),
                        isOnline = false,
                        testTag = "direct_other_avatar"
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = otherLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isOtherSpeaking) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (isOtherSpeaking) otherAccent else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = otherStatus,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isOtherSpeaking) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isOtherSpeaking) otherAccent else if (showSaveContactButton) SignalAmber else TextTertiary,
                        maxLines = 1
                    )
                }
            }

            if (showSaveContactButton) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSaveContactClick,
                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("direct_save_contact_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        tint = SignalAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Guardar contacto",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = SignalAmber
                    )
                }
            }
        }
    }
}
