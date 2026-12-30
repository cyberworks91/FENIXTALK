package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.AvatarOption
import com.example.data.local.NotificationToneOption
import com.example.data.local.UserProfile
import com.example.data.remote.ServerConnectionStatus
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelHighest
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

fun avatarIconFor(option: AvatarOption): ImageVector = when (option) {
    AvatarOption.PERSON -> Icons.Rounded.Person
    AvatarOption.RADIO -> Icons.Rounded.Radio
    AvatarOption.HEADSET -> Icons.Rounded.HeadsetMic
    AvatarOption.SHIELD -> Icons.Rounded.Shield
    AvatarOption.BOLT -> Icons.Rounded.Bolt
    AvatarOption.STAR -> Icons.Rounded.Star
    AvatarOption.EXPLORE -> Icons.Rounded.Explore
    AvatarOption.FLASH -> Icons.Rounded.GraphicEq
}

@Composable
fun UserAccountDialog(
    profile: UserProfile,
    serverUrl: String,
    serverStatus: ServerConnectionStatus,
    onConnectServer: (String) -> Unit,
    onDismiss: () -> Unit,
    onPreviewTone: (String) -> Unit,
    onSaveProfile: (name: String, phone: String, avatarKey: String, toneKey: String, description: String) -> Unit,
    onToggleHoldMode: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccountRequest: () -> Unit
) {
    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var phone by remember(profile.phoneNumber) { mutableStateOf(profile.phoneNumber) }
    var description by remember(profile.description) { mutableStateOf(profile.description) }
    var serverInput by remember(serverUrl) { mutableStateOf(serverUrl) }
    var selectedAvatar by remember(profile.avatarKey) { mutableStateOf(profile.avatarKey) }
    var selectedTone by remember(profile.notificationToneKey) { mutableStateOf(profile.notificationToneKey) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header with selected avatar preview
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SignalAmber.copy(alpha = 0.18f))
                            .border(1.5.dp, SignalAmber, CircleShape)
                    ) {
                        Icon(
                            imageVector = avatarIconFor(AvatarOption.fromKey(selectedAvatar)),
                            contentDescription = null,
                            tint = SignalAmber,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Mi usuario",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Nombre, icono, tono y seguridad",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Name & Phone
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre o indicativo") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SignalAmber,
                        unfocusedBorderColor = HairlineBorder,
                        focusedLabelColor = SignalAmber,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = SignalAmber,
                        focusedContainerColor = PanelElevated,
                        unfocusedContainerColor = PanelElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Tu número de teléfono") },
                    placeholder = { Text("+52 55 0000 0000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SignalAmber,
                        unfocusedBorderColor = HairlineBorder,
                        focusedLabelColor = SignalAmber,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = SignalAmber,
                        focusedContainerColor = PanelElevated,
                        unfocusedContainerColor = PanelElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_phone_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción o estado") },
                    placeholder = { Text("Ej: Disponible por radio") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SignalAmber,
                        unfocusedBorderColor = HairlineBorder,
                        focusedLabelColor = SignalAmber,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = SignalAmber,
                        focusedContainerColor = PanelElevated,
                        unfocusedContainerColor = PanelElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_description_input")
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Avatar / Icon Picker (2 clean rows of 4)
                Text(
                    text = "Icono de usuario",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                val avatarRows = remember { AvatarOption.entries.chunked(4) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    avatarRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { option ->
                                val active = selectedAvatar == option.key
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) SignalAmber.copy(alpha = 0.2f) else PanelElevated,
                                    border = BorderStroke(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) SignalAmber else HairlineBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedAvatar = option.key }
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

                Spacer(modifier = Modifier.height(16.dp))

                // Notification tone selector with live preview
                Text(
                    text = "Tono de notificación",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PanelElevated,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        NotificationToneOption.entries.forEach { tone ->
                            val isSelected = selectedTone == tone.key
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) RadioEmerald.copy(alpha = 0.14f) else ObsidianBg.copy(alpha = 0f))
                                    .clickable {
                                        selectedTone = tone.key
                                        onPreviewTone(tone.key)
                                    }
                                    .testTag("tone_option_${tone.key}")
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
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

                Spacer(modifier = Modifier.height(12.dp))

                // PTT Hold vs Tap mode
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PanelElevated,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                checkedThumbColor = ObsidianBg,
                                checkedTrackColor = SignalAmber
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Cloudflare ephemeral server section
                val statusColor = when (serverStatus) {
                    ServerConnectionStatus.CONNECTED -> RadioEmerald
                    ServerConnectionStatus.CONNECTING -> SignalAmber
                    ServerConnectionStatus.ERROR -> DangerCoral
                    ServerConnectionStatus.UNCONFIGURED -> TextTertiary
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PanelElevated,
                    border = BorderStroke(1.dp, if (serverStatus == ServerConnectionStatus.CONNECTED) RadioEmerald.copy(alpha = 0.5f) else HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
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
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Servidor Cloudflare",
                                    style = MaterialTheme.typography.titleSmall,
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
                        OutlinedTextField(
                            value = serverInput,
                            onValueChange = { serverInput = it },
                            placeholder = { Text("https://fenixtalk-server.tu-subdominio.workers.dev") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SignalAmber,
                                unfocusedBorderColor = HairlineBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = SignalAmber,
                                focusedContainerColor = AnodizedSurface,
                                unfocusedContainerColor = AnodizedSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloudflare_server_url_input")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Los mensajes y archivos se borran del servidor al entregarse o tras 3 días. Videos máx. 5 MB.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onConnectServer(serverInput) },
                            border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloudflare_connect_button")
                        ) {
                            Text(
                                text = if (serverInput.isBlank()) "Usar modo local" else "Conectar",
                                color = SignalAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Logout button (keeps account bound to device so user can sign back in)
                OutlinedButton(
                    onClick = {
                        onLogout()
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, HairlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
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

                Spacer(modifier = Modifier.height(10.dp))

                // Delete account danger button
                OutlinedButton(
                    onClick = onDeleteAccountRequest,
                    border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerCoral),
                    modifier = Modifier
                        .fillMaxWidth()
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

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cerrar", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSaveProfile(name, phone, selectedAvatar, selectedTone, description)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalAmber,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("user_save_button")
                    ) {
                        Text("Guardar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DeleteAccountSecurityDialog(
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    var acknowledged by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.5.dp, DangerCoral.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(DangerCoral.copy(alpha = 0.18f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = DangerCoral,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Advertencia de seguridad",
                            style = MaterialTheme.typography.titleLarge,
                            color = DangerCoral
                        )
                        Text(
                            text = "Acción irreversible",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Si eliminas tu cuenta, se borrarán permanentemente de este dispositivo:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PanelHighest,
                    border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("• Tu perfil, nombre, icono y tono", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("• Todos tus canales públicos y privados", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("• Todos tus contactos guardados", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("• Mensajes, audios guardados y archivos adjuntos", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { acknowledged = !acknowledged }
                        .padding(vertical = 4.dp)
                        .testTag("delete_account_checkbox_row")
                ) {
                    Checkbox(
                        checked = acknowledged,
                        onCheckedChange = { acknowledged = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = DangerCoral,
                            uncheckedColor = TextSecondary,
                            checkmarkColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("delete_account_checkbox")
                    )
                    Text(
                        text = "Entiendo que no podré recuperar estos datos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirmDelete()
                            onDismiss()
                        },
                        enabled = acknowledged,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DangerCoral,
                            contentColor = ObsidianBg,
                            disabledContainerColor = DangerCoral.copy(alpha = 0.25f),
                            disabledContentColor = TextTertiary
                        ),
                        modifier = Modifier.testTag("confirm_delete_account_button")
                    ) {
                        Text("Eliminar cuenta", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
