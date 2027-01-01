package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppThemeMode
import com.example.data.local.AvatarOption
import com.example.data.local.CustomToneRecord
import com.example.data.local.NotificationToneOption
import com.example.data.local.UserProfile
import com.example.data.remote.ServerConnectionStatus
import com.example.data.remote.ServerToneItem
import com.example.data.remote.UpdateCheckState
import com.example.data.repository.RadioRepository
import com.example.ui.components.UserAvatarImage
import com.example.ui.components.avatarIconFor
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

@Composable
fun UserSettingsScreen(
    profile: UserProfile,
    serverUrl: String,
    serverStatus: ServerConnectionStatus,
    currentVersionName: String,
    updateState: UpdateCheckState,
    onBack: () -> Unit,
    onPickProfilePhoto: () -> Unit,
    onClearProfilePhoto: () -> Unit,
    onOpenMicSettings: () -> Unit,
    onChangeThemeMode: (AppThemeMode) -> Unit,
    onReconnectServer: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateUrl: (String) -> Unit,
    onPreviewTone: (String) -> Unit,
    onSaveProfile: (name: String, phone: String, avatarKey: String, toneKey: String, description: String) -> Unit,
    onToggleHoldMode: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccountRequest: () -> Unit,
    customTones: List<CustomToneRecord> = emptyList(),
    serverTones: List<ServerToneItem> = emptyList(),
    onRefreshServerTones: () -> Unit = {},
    onPickCustomTone: () -> Unit = {},
    onSelectCustomTone: (CustomToneRecord) -> Unit = {},
    onDeleteCustomTone: (CustomToneRecord) -> Unit = {},
    onDownloadServerTone: (ServerToneItem) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var phone by remember(profile.phoneNumber) { mutableStateOf(profile.phoneNumber) }
    var description by remember(profile.description) { mutableStateOf(profile.description) }
    var selectedAvatar by remember(profile.avatarKey) { mutableStateOf(profile.avatarKey) }
    var selectedTone by remember(profile.notificationToneKey) { mutableStateOf(profile.notificationToneKey) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SignalAmber,
        unfocusedBorderColor = HairlineBorder,
        focusedLabelColor = SignalAmber,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = SignalAmber,
        focusedContainerColor = PanelElevated,
        unfocusedContainerColor = PanelElevated
    )

    val hasCustomPhoto = profile.avatarPhotoPath.isNotBlank()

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
                .imePadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("user_settings_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = TextPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "Mi usuario y ajustes",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Perfil, apariencia, micrófono y servidor",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Button(
                    onClick = {
                        onSaveProfile(name, phone, selectedAvatar, selectedTone, description)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalAmber,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("user_save_button_top")
                ) {
                    Text("Guardar", fontWeight = FontWeight.Bold)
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
                // Avatar photo & icon picker card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        UserAvatarImage(
                            profile = profile.copy(avatarKey = selectedAvatar),
                            size = 86.dp,
                            borderWidth = 2.5.dp,
                            borderColor = SignalAmber,
                            iconSize = 42.dp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onPickProfilePhoto,
                                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("upload_profile_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = SignalAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (hasCustomPhoto) "Cambiar foto" else "Subir foto",
                                    color = SignalAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (hasCustomPhoto) {
                                OutlinedButton(
                                    onClick = onClearProfilePhoto,
                                    border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("remove_profile_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = DangerCoral,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Quitar", color = DangerCoral)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "O elige un icono de usuario",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            if (hasCustomPhoto) {
                                Text(
                                    text = "Usando foto",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RadioEmerald
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val avatarRows = remember { AvatarOption.entries.chunked(4) }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            avatarRows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { option ->
                                        val active = !hasCustomPhoto && selectedAvatar == option.key
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (active) SignalAmber.copy(alpha = 0.2f) else PanelElevated,
                                            border = BorderStroke(
                                                width = if (active) 1.5.dp else 1.dp,
                                                color = if (active) SignalAmber else HairlineBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    selectedAvatar = option.key
                                                    if (hasCustomPhoto) onClearProfilePhoto()
                                                }
                                                .testTag("avatar_option_${option.key}")
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = avatarIconFor(option),
                                                    contentDescription = option.label,
                                                    tint = if (active) SignalAmber else TextSecondary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = option.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (active) TextPrimary else TextTertiary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Prominent Microphone Settings button card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(1.5.dp, SignalAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenMicSettings)
                        .testTag("open_mic_settings_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(SignalAmber.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ajustes de micrófono",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Filtro: ${profile.micSettings.voiceFilter.label} • Ganancia ${profile.micSettings.gainPercent.toInt()}% • ${if (profile.micSettings.highQualityAudio) "HD" else "Estándar"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Abrir ajustes de micrófono",
                            tint = SignalAmber,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Appearance (Dark / Light / Auto)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Apariencia de la aplicación",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Elige entre tema oscuro, claro o automático del sistema.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = profile.themeMode == mode
                                val icon = when (mode) {
                                    AppThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
                                    AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                    AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) SignalAmber.copy(alpha = 0.18f) else PanelElevated,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) SignalAmber else HairlineBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onChangeThemeMode(mode) }
                                        .testTag("theme_mode_${mode.key}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = mode.label,
                                            tint = if (selected) SignalAmber else TextSecondary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) SignalAmber else TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Identity fields card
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
                            text = "Datos de tu perfil",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nombre o indicativo") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_name_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Tu número de teléfono") },
                            placeholder = { Text("+52 55 0000 0000") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_phone_input")
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Descripción o estado") },
                            placeholder = { Text("Ej: Disponible por radio") },
                            maxLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_description_input")
                        )
                    }
                }

                // Radio & notification tone card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mantener para hablar",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (profile.holdToTalk) "Presiona sin soltar el micrófono" else "Toca una vez para abrir/cerrar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = profile.holdToTalk,
                                onCheckedChange = onToggleHoldMode,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SignalAmber
                                )
                            )
                        }

                        Text(
                            text = "Tono de notificación",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PanelElevated,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(6.dp)) {
                                NotificationToneOption.entries.forEach { tone ->
                                    val isSelected = profile.customToneId.isEmpty() && selectedTone == tone.key
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) RadioEmerald.copy(alpha = 0.14f) else Color.Transparent)
                                            .clickable {
                                                selectedTone = tone.key
                                                onPreviewTone(tone.key)
                                            }
                                            .testTag("tone_option_${tone.key}")
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (tone == NotificationToneOption.SILENT) {
                                                    Icons.Rounded.NotificationsOff
                                                } else {
                                                    Icons.Rounded.NotificationsActive
                                                },
                                                contentDescription = null,
                                                tint = if (isSelected) RadioEmerald else TextTertiary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = tone.label,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (isSelected) RadioEmerald else TextPrimary
                                            )
                                        }
                                        if (tone != NotificationToneOption.SILENT) {
                                            Icon(
                                                imageVector = Icons.Rounded.VolumeUp,
                                                contentDescription = "Probar tono",
                                                tint = if (isSelected) RadioEmerald else TextTertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onPickCustomTone,
                            border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("upload_custom_tone_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Subir mi propio tono (audio)",
                                color = SignalAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (customTones.isNotEmpty()) {
                            Text(
                                text = "Mis tonos guardados",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextSecondary
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PanelElevated,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(6.dp)) {
                                    customTones.forEach { customTone ->
                                        val isActive = profile.customToneId == customTone.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isActive) RadioEmerald.copy(alpha = 0.14f) else Color.Transparent)
                                                .clickable { onSelectCustomTone(customTone) }
                                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                                .testTag("custom_tone_${customTone.id}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MusicNote,
                                                contentDescription = null,
                                                tint = if (isActive) RadioEmerald else SignalAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = customTone.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = if (isActive) RadioEmerald else TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (customTone.isFromServer) "Descargado del servidor" else "Tono propio",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextTertiary
                                                )
                                            }
                                            IconButton(
                                                onClick = { onSelectCustomTone(customTone) },
                                                modifier = Modifier.testTag("play_custom_tone_${customTone.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VolumeUp,
                                                    contentDescription = "Probar y usar tono",
                                                    tint = if (isActive) RadioEmerald else TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteCustomTone(customTone) },
                                                modifier = Modifier.testTag("delete_custom_tone_${customTone.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Eliminar tono",
                                                    tint = DangerCoral,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Server downloadable tones
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Tonos del servidor (${serverTones.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextSecondary
                            )
                            IconButton(
                                onClick = onRefreshServerTones,
                                modifier = Modifier.testTag("refresh_server_tones_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Actualizar tonos del servidor",
                                    tint = SignalAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (serverTones.isEmpty()) {
                            Text(
                                text = "Toca actualizar para buscar tonos nuevos publicados por el administrador.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextTertiary
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PanelElevated,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(6.dp)) {
                                    serverTones.forEach { sTone ->
                                        val downloaded = customTones.firstOrNull { it.id == "srv_${sTone.id}" || it.id == sTone.id }
                                        val isActive = downloaded != null && profile.customToneId == downloaded.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MusicNote,
                                                contentDescription = null,
                                                tint = if (isActive) RadioEmerald else SignalAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sTone.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (isActive) RadioEmerald else TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = RadioRepository.formatFileSize(sTone.sizeBytes),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextTertiary
                                                )
                                            }
                                            if (downloaded != null) {
                                                OutlinedButton(
                                                    onClick = { onSelectCustomTone(downloaded) },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isActive) RadioEmerald else SignalAmber.copy(alpha = 0.6f)
                                                    ),
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Text(
                                                        text = if (isActive) "Activo" else "Usar",
                                                        color = if (isActive) RadioEmerald else SignalAmber,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            } else {
                                                OutlinedButton(
                                                    onClick = { onDownloadServerTone(sTone) },
                                                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.65f)),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("download_server_tone_${sTone.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Download,
                                                        contentDescription = null,
                                                        tint = SignalAmber,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Bajar", color = SignalAmber, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Cloudflare server section
                val statusColor = when (serverStatus) {
                    ServerConnectionStatus.CONNECTED -> RadioEmerald
                    ServerConnectionStatus.CONNECTING -> SignalAmber
                    ServerConnectionStatus.ERROR -> DangerCoral
                    ServerConnectionStatus.UNCONFIGURED -> TextTertiary
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(
                        1.dp,
                        if (serverStatus == ServerConnectionStatus.CONNECTED) RadioEmerald.copy(alpha = 0.5f) else HairlineBorder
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
                                Icon(
                                    imageVector = Icons.Rounded.Cloud,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Servidor Cloudflare",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = serverStatus.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusColor
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PanelElevated,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = serverUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "FenixTalk funciona siempre con este único servidor. Los mensajes y archivos se borran al entregarse o tras 3 días. Videos máx. 5 MB.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onReconnectServer,
                            border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloudflare_connect_button")
                        ) {
                            Text(
                                text = "Probar conexión",
                                color = SignalAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // App Updates section (GitHub Releases)
                val updateAccent = when (updateState) {
                    is UpdateCheckState.UpdateAvailable -> SignalAmber
                    is UpdateCheckState.UpToDate -> RadioEmerald
                    is UpdateCheckState.Error -> DangerCoral
                    else -> TextSecondary
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(
                        1.dp,
                        when (updateState) {
                            is UpdateCheckState.UpdateAvailable -> SignalAmber.copy(alpha = 0.65f)
                            is UpdateCheckState.UpToDate -> RadioEmerald.copy(alpha = 0.45f)
                            else -> HairlineBorder
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = if (updateState is UpdateCheckState.UpdateAvailable) SignalAmber else TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Actualización",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PanelElevated,
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Text(
                                    text = "v$currentVersionName",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        when (updateState) {
                            UpdateCheckState.Idle -> {
                                Text(
                                    text = "Revisa si hay una nueva versión de FenixTalk publicada en GitHub.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            UpdateCheckState.Checking -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = SignalAmber
                                    )
                                    Text(
                                        text = "Buscando actualizaciones…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            is UpdateCheckState.UpToDate -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = RadioEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Tienes la última versión instalada (v${updateState.currentVersion}).",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = RadioEmerald
                                    )
                                }
                            }

                            is UpdateCheckState.UpdateAvailable -> {
                                val release = updateState.release
                                val sizeLabel = if (release.apkSizeBytes > 0L) {
                                    String.format(
                                        java.util.Locale.getDefault(),
                                        " • %.1f MB",
                                        release.apkSizeBytes / (1024.0 * 1024.0)
                                    )
                                } else {
                                    ""
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SignalAmber.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Nueva versión disponible: v${release.versionName}$sizeLabel",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = SignalAmber
                                        )
                                        Text(
                                            text = release.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary,
                                            maxLines = 8,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onOpenUpdateUrl(release.downloadUrl) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SignalAmber,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("download_update_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Descargar actualización", fontWeight = FontWeight.Bold)
                                }
                            }

                            UpdateCheckState.NotConfigured -> {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = SignalAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Aún falta vincular el repositorio de GitHub (usuario/repositorio) para comprobar nuevas versiones.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            is UpdateCheckState.Error -> {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = updateAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = updateState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DangerCoral
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onCheckUpdates,
                            enabled = updateState !is UpdateCheckState.Checking,
                            border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("check_updates_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Buscar actualizaciones",
                                color = SignalAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Account actions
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
                        Button(
                            onClick = {
                                onSaveProfile(name, phone, selectedAvatar, selectedTone, description)
                                onBack()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalAmber,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("user_save_button")
                        ) {
                            Text("Guardar cambios", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onLogout,
                            border = BorderStroke(1.dp, HairlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cerrar sesión", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onDeleteAccountRequest,
                            border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerCoral),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("delete_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Eliminar cuenta", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
