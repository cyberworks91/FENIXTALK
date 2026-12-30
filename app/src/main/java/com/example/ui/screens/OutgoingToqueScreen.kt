package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PrivateCyan
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.OutgoingToqueState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

private data class CelebrationSpark(
    val angleRad: Float,
    val speedFraction: Float,
    val radiusDp: Float,
    val colorIndex: Int
)

@Composable
fun OutgoingToqueOverlay(
    state: OutgoingToqueState,
    onCancel: () -> Unit,
    onOpenChatNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (state.isAccepted) onOpenChatNow() else onCancel()
    }

    var remainingMs by remember(state.id) { mutableLongStateOf(state.durationMs) }

    LaunchedEffect(state.id, state.isAccepted) {
        if (state.isAccepted) return@LaunchedEffect
        val startedAt = System.currentTimeMillis()
        while (!state.isAccepted) {
            val elapsed = System.currentTimeMillis() - startedAt
            val left = (state.durationMs - elapsed).coerceAtLeast(0L)
            remainingMs = left
            if (left <= 0L) break
            delay(50L)
        }
    }

    val secondsLeft = ceil(remainingMs / 1000.0).toInt().coerceIn(0, 10)
    val progress = (remainingMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)

    // Pulsing rings while waiting
    val pulseTransition = rememberInfiniteTransition(label = "outgoing_toque_pulse")
    val ring1Scale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "out_ring1_scale"
    )
    val ring1Alpha by pulseTransition.animateFloat(
        initialValue = 0.52f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "out_ring1_alpha"
    )
    val ring2Scale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, delayMillis = 320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "out_ring2_scale"
    )
    val ring2Alpha by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, delayMillis = 320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "out_ring2_alpha"
    )

    // Flashy celebration animation triggered when recipient taps "Me interesa"
    val burstProgress = remember(state.id) { Animatable(0f) }
    val badgePopScale = remember(state.id) { Animatable(0.6f) }

    LaunchedEffect(state.isAccepted) {
        if (state.isAccepted) {
            badgePopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }
    LaunchedEffect(state.isAccepted) {
        if (state.isAccepted) {
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing)
            )
        }
    }

    val sparks = remember(state.id) {
        val count = 28
        List(count) { idx ->
            val angle = ((2.0 * PI * idx) / count + (idx % 3) * 0.14).toFloat()
            val speed = 0.55f + ((idx * 37) % 100) / 140f
            val r = 4f + (idx % 4) * 2.2f
            CelebrationSpark(
                angleRad = angle,
                speedFraction = speed,
                radiusDp = r,
                colorIndex = idx % 3
            )
        }
    }

    val emeraldColor = RadioEmerald
    val amberColor = SignalAmber
    val cyanColor = PrivateCyan

    val topGlow = if (state.isAccepted) emeraldColor.copy(alpha = 0.34f) else amberColor.copy(alpha = 0.22f)
    val accent = if (state.isAccepted) emeraldColor else amberColor

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        topGlow,
                        ObsidianBg.copy(alpha = 0.96f),
                        ObsidianBg
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("outgoing_toque_overlay")
    ) {
        // Confetti & shockwave particle burst behind the center badge when accepted
        if (state.isAccepted) {
            val p = burstProgress.value
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.46f)
                val maxRadius = size.minDimension * 0.52f

                // Expanding shockwave rings
                if (p < 1f) {
                    drawCircle(
                        color = emeraldColor.copy(alpha = (1f - p) * 0.65f),
                        radius = maxRadius * p,
                        center = center,
                        style = Stroke(width = (10.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(2f))
                    )
                    val innerP = (p * 1.25f).coerceAtMost(1f)
                    drawCircle(
                        color = amberColor.copy(alpha = (1f - innerP) * 0.55f),
                        radius = maxRadius * 0.72f * innerP,
                        center = center,
                        style = Stroke(width = (6.dp.toPx() * (1f - innerP * 0.5f)).coerceAtLeast(1.5f))
                    )
                }

                // Radiating sparkle dots
                val sparkAlpha = (1f - (p * 0.92f)).coerceIn(0f, 1f)
                sparks.forEach { spark ->
                    val dist = maxRadius * spark.speedFraction * p
                    val cx = center.x + cos(spark.angleRad) * dist
                    val cy = center.y + sin(spark.angleRad) * dist
                    val color = when (spark.colorIndex) {
                        0 -> emeraldColor
                        1 -> amberColor
                        else -> cyanColor
                    }
                    drawCircle(
                        color = color.copy(alpha = sparkAlpha),
                        radius = spark.radiusDp.dp.toPx() * (1f - p * 0.35f),
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top status badge + countdown bar
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isAccepted) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.isAccepted) {
                                "¡Accedió al toque!"
                            } else {
                                "Dando toque · ${secondsLeft}s"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                    }
                }

                if (!state.isAccepted) {
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = SignalAmber,
                        trackColor = HairlineBorder.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }

            // Center pulsing / celebrating avatar
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(204.dp)
                ) {
                    if (!state.isAccepted) {
                        Box(
                            modifier = Modifier
                                .size(124.dp)
                                .scale(ring1Scale)
                                .alpha(ring1Alpha)
                                .border(2.5.dp, SignalAmber, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(124.dp)
                                .scale(ring2Scale)
                                .alpha(ring2Alpha)
                                .border(2.dp, RadioEmerald, CircleShape)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(128.dp)
                            .scale(if (state.isAccepted) badgePopScale.value else 1f)
                            .clip(CircleShape)
                            .background(if (state.isAccepted) RadioEmerald.copy(alpha = 0.22f) else PanelElevated)
                            .border(3.dp, accent, CircleShape)
                    ) {
                        if (state.isAccepted) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Toque aceptado",
                                tint = RadioEmerald,
                                modifier = Modifier.size(68.dp)
                            )
                        } else {
                            Text(
                                text = state.targetName.trim().take(1).uppercase().ifEmpty { "?" },
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 52.sp
                                ),
                                color = SignalAmber
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = if (state.isAccepted) {
                        "¡${state.responderName.ifBlank { state.targetName }} aceptó tu toque!"
                    } else {
                        state.targetName.ifBlank { state.targetPhone }
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                if (!state.isAccepted && state.targetPhone.isNotBlank() && state.targetPhone != state.targetName) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = state.targetPhone,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (state.isAccepted) {
                        "Abriendo el chat…"
                    } else {
                        "Esperando respuesta…"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    textAlign = TextAlign.Center
                )
            }

            // Bottom action: "Terminar toque" while ringing, or "Ir al chat" when accepted
            if (state.isAccepted) {
                Button(
                    onClick = onOpenChatNow,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RadioEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .height(60.dp)
                        .testTag("outgoing_toque_open_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Ir al chat",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else {
                Button(
                    onClick = onCancel,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .height(60.dp)
                        .testTag("outgoing_toque_cancel_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Terminar toque",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
