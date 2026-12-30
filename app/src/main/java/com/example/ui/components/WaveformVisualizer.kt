package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrivateCyan
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalLiveRed
import kotlin.math.sin

@Composable
fun RadioWaveformMeter(
    amplitudes: List<Float>,
    isRecording: Boolean,
    isPlaying: Boolean,
    isPrivateChannel: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform_idle")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val activeColor = when {
        isRecording -> SignalLiveRed
        isPlaying -> SignalAmber
        isPrivateChannel -> PrivateCyan
        else -> RadioEmerald
    }
    val idleBorderColor = HairlineBorder

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        val barCount = if (amplitudes.isEmpty()) 28 else amplitudes.size
        val spacing = 5.dp.toPx()
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(3.dp.toPx())
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val normalized = when {
                isRecording -> amplitudes.getOrElse(i) { 0.12f }.coerceIn(0.10f, 1f)
                isPlaying -> {
                    val ripple = 0.48f + 0.36f * sin(phase * 2.2f + i * 0.55f)
                    ripple.coerceIn(0.14f, 0.92f)
                }
                else -> {
                    val idle = 0.12f + 0.08f * sin(phase + i * 0.45f)
                    idle.coerceIn(0.08f, 0.24f)
                }
            }
            val barHeight = (size.height * normalized).coerceAtLeast(6.dp.toPx())
            val x = i * (barWidth + spacing)
            val y = centerY - barHeight / 2f

            val barColor: Brush = if (isRecording || isPlaying) {
                Brush.verticalGradient(
                    colors = listOf(activeColor, activeColor.copy(alpha = 0.45f)),
                    startY = y,
                    endY = y + barHeight
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(activeColor.copy(alpha = 0.55f), idleBorderColor.copy(alpha = 0.7f)),
                    startY = y,
                    endY = y + barHeight
                )
            }

            drawRoundRect(
                brush = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun MiniVoiceBars(
    progress: Float,
    isPlaying: Boolean,
    accentColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.height(22.dp)) {
        val heights = floatArrayOf(0.32f, 0.65f, 0.45f, 0.92f, 0.70f, 0.38f, 0.85f, 0.58f, 0.96f, 0.44f, 0.76f, 0.50f, 0.68f, 0.35f, 0.82f, 0.48f, 0.62f, 0.30f)
        val count = heights.size
        val spacing = 2.5.dp.toPx()
        val barWidth = ((size.width - spacing * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f

        for (i in 0 until count) {
            val h = (size.height * heights[i]).coerceAtLeast(4.dp.toPx())
            val x = i * (barWidth + spacing)
            val fraction = i.toFloat() / count.toFloat()
            val color = if (isPlaying && fraction <= progress) accentColor else inactiveColor
            drawRoundRect(
                color = color,
                topLeft = Offset(x, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
