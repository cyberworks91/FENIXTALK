package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.MicSettings
import com.example.data.local.VoiceFilterOption
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlin.math.roundToInt

@Composable
fun MicSettingsScreen(
    micSettings: MicSettings,
    isTesting: Boolean,
    testLevel: Float,
    onBack: () -> Unit,
    onUpdateSettings: (MicSettings) -> Unit,
    onToggleMicTest: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("mic_settings_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = TextPrimary
                    )
                }
                Column {
                    Text(
                        text = "Ajustes de micrófono",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Calidad, ganancia, ruido y filtros de voz",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Mic Test Meter card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isTesting) RadioEmerald.copy(alpha = 0.65f) else HairlineBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (isTesting) RadioEmerald.copy(alpha = 0.18f) else SignalAmber.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = if (isTesting) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = if (isTesting) RadioEmerald else SignalAmber,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Prueba de micrófono",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (isTesting) "Habla para ver el nivel real" else "Verifica tu ganancia y reducción de ruido",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isTesting) RadioEmerald else TextSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // VU level bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PanelElevated)
                        ) {
                            val clamped = if (isTesting) testLevel.coerceIn(0f, 1f) else 0f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(clamped)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(RadioEmerald, SignalAmber, DangerCoral)
                                        )
                                    )
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = onToggleMicTest,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isTesting) DangerCoral else SignalAmber,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("mic_test_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isTesting) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTesting) "Detener prueba" else "Probar micrófono",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Gain & Audio Quality parameters
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Calidad y sensibilidad",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ganancia del micrófono",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SignalAmber.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "${micSettings.gainPercent.roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SignalAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Slider(
                                value = micSettings.gainPercent,
                                onValueChange = { onUpdateSettings(micSettings.copy(gainPercent = it)) },
                                valueRange = 50f..200f,
                                colors = SliderDefaults.colors(
                                    thumbColor = SignalAmber,
                                    activeTrackColor = SignalAmber,
                                    inactiveTrackColor = PanelElevated
                                ),
                                modifier = Modifier.testTag("mic_gain_slider")
                            )
                        }

                        MicToggleRow(
                            title = "Audio HD (48 kHz / 128 kbps)",
                            subtitle = "Mayor nitidez en notas de voz y transmisión",
                            checked = micSettings.highQualityAudio,
                            onCheckedChange = { onUpdateSettings(micSettings.copy(highQualityAudio = it)) },
                            testTag = "mic_toggle_hq"
                        )
                        MicToggleRow(
                            title = "Supresión de ruido",
                            subtitle = "Reduce viento, tráfico y ruido de fondo",
                            checked = micSettings.noiseSuppression,
                            onCheckedChange = { onUpdateSettings(micSettings.copy(noiseSuppression = it)) },
                            testTag = "mic_toggle_noise"
                        )
                        MicToggleRow(
                            title = "Control automático de ganancia",
                            subtitle = "Nivela tu volumen al hablar cerca o lejos",
                            checked = micSettings.autoGainControl,
                            onCheckedChange = { onUpdateSettings(micSettings.copy(autoGainControl = it)) },
                            testTag = "mic_toggle_agc"
                        )
                        MicToggleRow(
                            title = "Cancelación de eco",
                            subtitle = "Evita acoples cuando usas altavoz",
                            checked = micSettings.echoCancellation,
                            onCheckedChange = { onUpdateSettings(micSettings.copy(echoCancellation = it)) },
                            testTag = "mic_toggle_echo"
                        )
                    }
                }

                // Voice Filters
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Filtros de voz (opcional)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Cambia el carácter de tu voz o mejora su claridad al reproducir y hablar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        VoiceFilterOption.entries.forEach { filter ->
                            val selected = micSettings.voiceFilter == filter
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) SignalAmber.copy(alpha = 0.16f) else PanelElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) SignalAmber else HairlineBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onUpdateSettings(micSettings.copy(voiceFilterKey = filter.key))
                                    }
                                    .testTag("voice_filter_${filter.key}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = voiceFilterIconFor(filter),
                                        contentDescription = null,
                                        tint = if (selected) SignalAmber else TextSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = filter.label,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = if (selected) SignalAmber else TextPrimary
                                        )
                                        Text(
                                            text = filter.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Seleccionado",
                                            tint = SignalAmber,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = micSettings.voiceFilter != VoiceFilterOption.NORMAL) {
                            Column(modifier = Modifier.padding(top = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Intensidad del filtro",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${(micSettings.filterIntensity * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SignalAmber
                                    )
                                }
                                Slider(
                                    value = micSettings.filterIntensity,
                                    onValueChange = { onUpdateSettings(micSettings.copy(filterIntensity = it)) },
                                    valueRange = 0.1f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = SignalAmber,
                                        activeTrackColor = SignalAmber,
                                        inactiveTrackColor = PanelElevated
                                    ),
                                    modifier = Modifier.testTag("mic_filter_intensity_slider")
                                )
                            }
                        }
                    }
                }

                // Reset defaults button
                OutlinedButton(
                    onClick = { onUpdateSettings(MicSettings()) },
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mic_reset_defaults_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restaurar valores predeterminados", color = TextSecondary, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun MicToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = RadioEmerald
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun voiceFilterIconFor(option: VoiceFilterOption): ImageVector = when (option) {
    VoiceFilterOption.NORMAL -> Icons.Rounded.Mic
    VoiceFilterOption.STUDIO -> Icons.Rounded.AutoAwesome
    VoiceFilterOption.RADIO -> Icons.Rounded.Radio
    VoiceFilterOption.DEEP -> Icons.Rounded.RecordVoiceOver
    VoiceFilterOption.HIGH -> Icons.Rounded.GraphicEq
    VoiceFilterOption.ROBOT -> Icons.Rounded.SmartToy
    VoiceFilterOption.CAVE -> Icons.Rounded.SurroundSound
}
