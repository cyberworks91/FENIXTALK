package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelIconOption
import com.example.data.local.ChannelMemberEntity
import com.example.data.local.ContactEntity
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LcdAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelHighest
import com.example.ui.theme.PrivateCyan
import com.example.ui.theme.PrivateCyanDim
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.RadioEmeraldDim
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

fun channelIconFor(option: ChannelIconOption): ImageVector = when (option) {
    ChannelIconOption.PUBLIC -> Icons.Rounded.Public
    ChannelIconOption.LOCK -> Icons.Rounded.Lock
    ChannelIconOption.RADIO -> Icons.Rounded.Radio
    ChannelIconOption.GROUPS -> Icons.Rounded.Groups
    ChannelIconOption.SHIELD -> Icons.Rounded.Shield
    ChannelIconOption.TRUCK -> Icons.Rounded.LocalShipping
    ChannelIconOption.CAMPAIGN -> Icons.Rounded.Campaign
    ChannelIconOption.BUILD -> Icons.Rounded.Build
    ChannelIconOption.HEADSET -> Icons.Rounded.HeadsetMic
    ChannelIconOption.STAR -> Icons.Rounded.Star
}

@Composable
fun ChannelSettingsScreen(
    channel: ChannelEntity,
    members: List<ChannelMemberEntity>,
    savedContacts: List<ContactEntity>,
    onBack: () -> Unit,
    onToggleSaveAudio: () -> Unit,
    onSaveDetails: (name: String, description: String, iconKey: String) -> Unit,
    onAddMember: (name: String, phone: String) -> Unit,
    onToggleAdmin: (ChannelMemberEntity) -> Unit,
    onRemoveMember: (ChannelMemberEntity) -> Unit,
    onLeaveChannel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val isAdmin = channel.ownerIsAdmin
    val isDirect = channel.isDirectChat
    val accent = if (channel.isPrivate) PrivateCyan else RadioEmerald
    val accentDim = if (channel.isPrivate) PrivateCyanDim else RadioEmeraldDim

    var nameInput by remember(channel.id, channel.name) { mutableStateOf(channel.name) }
    var descInput by remember(channel.id, channel.description) { mutableStateOf(channel.description) }
    var selectedIconKey by remember(channel.id, channel.iconKey) { mutableStateOf(channel.iconKey) }

    var showLeaveDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var memberPendingRemove by remember { mutableStateOf<ChannelMemberEntity?>(null) }

    val sortedMembers = remember(members) {
        members.sortedWith(
            compareByDescending<ChannelMemberEntity> { it.isSelf }
                .thenBy { it.displayName.lowercase() }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
        ) {
            // Top bar
            Surface(
                color = AnodizedSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("channel_settings_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = if (isDirect) "Configuración del chat" else "Configuración del canal",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "${channel.code} • ${if (isAdmin) "Administrador" else "Miembro"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAdmin) SignalAmber else TextSecondary
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Identity Card: Icon, Name, Description (editable only if Admin!)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = AnodizedSurface,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(if (isDirect) CircleShape else RoundedCornerShape(16.dp))
                                        .background(accentDim)
                                        .border(
                                            1.5.dp,
                                            accent,
                                            if (isDirect) CircleShape else RoundedCornerShape(16.dp)
                                        )
                                ) {
                                    Icon(
                                        imageVector = channelIconFor(
                                            ChannelIconOption.fromKey(selectedIconKey, channel.isPrivate)
                                        ),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = nameInput.ifBlank { channel.name },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isDirect) {
                                            channel.contactPhone ?: channel.code
                                        } else {
                                            "${channel.code} • ${channel.frequencyMhz} MHz • ${if (channel.isPrivate) "Privado" else "Público"}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LcdAmber
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            if (isAdmin) {
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    label = { Text(if (isDirect) "Nombre del chat" else "Título del canal") },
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
                                        .testTag("settings_channel_name_input")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = descInput,
                                    onValueChange = { descInput = it },
                                    label = { Text("Descripción") },
                                    maxLines = 3,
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
                                        .testTag("settings_channel_desc_input")
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Icono del canal",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                val rows = remember { ChannelIconOption.entries.chunked(5) }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rows.forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowItems.forEach { option ->
                                                val selected = selectedIconKey == option.key
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (selected) accentDim else PanelElevated,
                                                    border = BorderStroke(
                                                        width = if (selected) 1.5.dp else 1.dp,
                                                        color = if (selected) accent else HairlineBorder
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { selectedIconKey = option.key }
                                                        .testTag("channel_icon_${option.key}")
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(vertical = 12.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = channelIconFor(option),
                                                            contentDescription = option.label,
                                                            tint = if (selected) accent else TextSecondary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { onSaveDetails(nameInput, descInput, selectedIconKey) },
                                    enabled = nameInput.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SignalAmber,
                                        contentColor = ObsidianBg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_save_details_button")
                                ) {
                                    Text("Guardar cambios", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                if (channel.description.isNotBlank()) {
                                    Text(
                                        text = channel.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Solo los administradores pueden cambiar el título, icono o descripción.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary
                                )
                            }
                        }
                    }
                }

                // Guardar audios switch (moved here cleanly inside Settings!)
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AnodizedSurface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (channel.saveAudioEnabled) SignalAmber.copy(alpha = 0.55f) else HairlineBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleSaveAudio)
                            .testTag("settings_save_audio_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (channel.saveAudioEnabled) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = null,
                                    tint = if (channel.saveAudioEnabled) SignalAmber else TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Guardar audios",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (channel.saveAudioEnabled) SignalAmber else TextPrimary
                                    )
                                    Text(
                                        text = if (channel.saveAudioEnabled) {
                                            "Se guardan en este dispositivo mientras escuchas."
                                        } else {
                                            "Desactivado: no se guarda ningún audio."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = channel.saveAudioEnabled,
                                onCheckedChange = { onToggleSaveAudio() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBg,
                                    checkedTrackColor = SignalAmber
                                ),
                                modifier = Modifier.testTag("settings_save_audio_switch")
                            )
                        }
                    }
                }

                // Members list header + Add Member button (if admin & group channel)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Usuarios (${sortedMembers.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (isAdmin && !isDirect) {
                            OutlinedButton(
                                onClick = { showAddMemberDialog = true },
                                border = BorderStroke(1.dp, PrivateCyan.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("settings_add_member_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    tint = PrivateCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Añadir", color = PrivateCyan)
                            }
                        }
                    }
                }

                // Compact members list with admin toggle & remove user (for admins)
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AnodizedSurface,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            sortedMembers.forEachIndexed { index, member ->
                                if (index > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(HairlineBorder.copy(alpha = 0.55f))
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (member.isAdmin) SignalAmber.copy(alpha = 0.18f) else PanelHighest)
                                    ) {
                                        Text(
                                            text = member.displayName.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (member.isAdmin) SignalAmber else TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (member.isSelf) "${member.displayName} (Tú)" else member.displayName,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (member.isAdmin) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = SignalAmber.copy(alpha = 0.18f),
                                                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.5f))
                                                ) {
                                                    Text(
                                                        text = "ADMIN",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = SignalAmber,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (member.phoneNumber.isNotBlank()) {
                                            Text(
                                                text = member.phoneNumber,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextTertiary
                                            )
                                        }
                                    }

                                    if (isAdmin && !member.isSelf && !isDirect) {
                                        IconButton(
                                            onClick = { onToggleAdmin(member) },
                                            modifier = Modifier.testTag("toggle_admin_${member.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AdminPanelSettings,
                                                contentDescription = if (member.isAdmin) "Quitar admin" else "Hacer admin",
                                                tint = if (member.isAdmin) SignalAmber else TextSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { memberPendingRemove = member },
                                            modifier = Modifier.testTag("remove_member_${member.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonRemove,
                                                contentDescription = "Eliminar usuario del canal",
                                                tint = DangerCoral,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Leave channel danger button
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { showLeaveDialog = true },
                        border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("leave_channel_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDirect) "Salir y eliminar chat" else "Salir del canal",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            containerColor = AnodizedSurface,
            title = {
                Text(
                    text = if (isDirect) "¿Salir de este chat?" else "¿Salir del canal?",
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "Se eliminará ${channel.name} de tu lista local junto con sus mensajes y audios guardados.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveDialog = false
                        onLeaveChannel()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerCoral,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier.testTag("confirm_leave_channel")
                ) {
                    Text("Salir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    memberPendingRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { memberPendingRemove = null },
            containerColor = AnodizedSurface,
            title = { Text("Eliminar usuario", color = TextPrimary) },
            text = { Text("¿Deseas eliminar a ${target.displayName} de este canal?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveMember(target)
                        memberPendingRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerCoral,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text("Eliminar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { memberPendingRemove = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    if (showAddMemberDialog) {
        AddChannelMemberDialog(
            savedContacts = savedContacts,
            onDismiss = { showAddMemberDialog = false },
            onAdd = { name, phone ->
                onAddMember(name, phone)
                showAddMemberDialog = false
            }
        )
    }
}

@Composable
internal fun AddChannelMemberDialog(
    savedContacts: List<ContactEntity>,
    onDismiss: () -> Unit,
    onAdd: (name: String, phone: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Añadir usuario al canal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Número de teléfono *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SignalAmber,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = SignalAmber,
                        focusedContainerColor = PanelElevated,
                        unfocusedContainerColor = PanelElevated
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SignalAmber,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = SignalAmber,
                        focusedContainerColor = PanelElevated,
                        unfocusedContainerColor = PanelElevated
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (savedContacts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "O elegir de tus contactos:",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    savedContacts.take(4).forEach { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAdd(contact.displayName, contact.phoneNumber) }
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(contact.displayName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text(contact.phoneNumber, style = MaterialTheme.typography.labelSmall, color = LcdAmber)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onAdd(name, phone) },
                        enabled = phone.trim().length >= 6,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalAmber,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Text("Añadir", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
