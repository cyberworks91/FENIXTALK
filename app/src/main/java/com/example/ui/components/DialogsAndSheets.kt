package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.ChannelEntity
import com.example.data.local.UserProfile
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.HairlineBorder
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
import java.io.File

@Composable
private fun radioTextFieldColors() = OutlinedTextFieldDefaults.colors(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentPickerSheet(
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickImage: () -> Unit,
    onPickDocument: () -> Unit,
    onPickAnyFile: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AnodizedSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Adjuntar",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Elige foto, imágenes, documentos o cualquier archivo.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AttachOptionCard(
                    title = "Foto",
                    subtitle = "Cámara",
                    icon = Icons.Rounded.PhotoCamera,
                    accent = SignalAmber,
                    testTag = "attach_camera_option",
                    onClick = {
                        onDismiss()
                        onTakePhoto()
                    },
                    modifier = Modifier.weight(1f)
                )
                AttachOptionCard(
                    title = "Imágenes",
                    subtitle = "Galería",
                    icon = Icons.Rounded.PhotoLibrary,
                    accent = PrivateCyan,
                    testTag = "attach_image_option",
                    onClick = {
                        onDismiss()
                        onPickImage()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AttachOptionCard(
                    title = "Documentos",
                    subtitle = "PDF, Word, TXT",
                    icon = Icons.Rounded.Description,
                    accent = RadioEmerald,
                    testTag = "attach_document_option",
                    onClick = {
                        onDismiss()
                        onPickDocument()
                    },
                    modifier = Modifier.weight(1f)
                )
                AttachOptionCard(
                    title = "Archivos",
                    subtitle = "Cualquier archivo",
                    icon = Icons.Rounded.FolderOpen,
                    accent = SignalAmber,
                    testTag = "attach_file_option",
                    onClick = {
                        onDismiss()
                        onPickAnyFile()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AttachOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PanelElevated,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 18.dp, horizontal = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary
            )
        }
    }
}

@Composable
fun CreateChannelDialog(
    initialPrivate: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, isPrivate: Boolean, pin: String?, phone: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(initialPrivate) }
    var pinCode by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = "Crear canal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Configura una nueva frecuencia pública o privada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = !isPrivate,
                        onClick = { isPrivate = false },
                        label = { Text("Público") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RadioEmeraldDim,
                            selectedLabelColor = RadioEmerald,
                            selectedLeadingIconColor = RadioEmerald
                        ),
                        modifier = Modifier.testTag("channel_type_public")
                    )
                    FilterChip(
                        selected = isPrivate,
                        onClick = { isPrivate = true },
                        label = { Text("Privado") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrivateCyanDim,
                            selectedLabelColor = PrivateCyan,
                            selectedLeadingIconColor = PrivateCyan
                        ),
                        modifier = Modifier.testTag("channel_type_private")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del canal") },
                    placeholder = { Text(if (isPrivate) "Ej. Familia, Guardia" else "Ej. Convoy Norte") },
                    singleLine = true,
                    colors = radioTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_channel_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    maxLines = 2,
                    colors = radioTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isPrivate) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { input ->
                            if (input.length <= 6 && input.all { it.isDigit() }) {
                                pinCode = input
                            }
                        },
                        label = { Text("PIN de acceso (opcional)") },
                        placeholder = { Text("4 dígitos, ej. 2026") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = radioTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_channel_pin_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text("Número de teléfono (opcional)") },
                        placeholder = { Text("+52 55 1234 5678") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Rounded.Phone, contentDescription = null, tint = PrivateCyan)
                        },
                        colors = radioTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_channel_phone_input")
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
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
                            if (name.isNotBlank()) {
                                onCreate(name, description, isPrivate, pinCode, contactPhone)
                                onDismiss()
                            }
                        },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalAmber,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("create_channel_submit")
                    ) {
                        Text("Crear", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddContactDialog(
    prefilledName: String = "",
    prefilledPhone: String = "",
    onPickFromAgenda: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, alias: String, openNow: Boolean) -> Unit
) {
    var name by remember(prefilledName) { mutableStateOf(prefilledName) }
    var phone by remember(prefilledPhone) { mutableStateOf(prefilledPhone) }
    var alias by remember { mutableStateOf("") }
    var openNow by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = "Contactar por teléfono",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Agrega un número para abrir un canal privado directo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onPickFromAgenda,
                    border = BorderStroke(1.dp, PrivateCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_from_agenda_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Contacts,
                        contentDescription = null,
                        tint = PrivateCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Elegir de mi agenda", color = PrivateCyan)
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Número de teléfono *") },
                    placeholder = { Text("+1 555 010 2030") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = SignalAmber)
                    },
                    colors = radioTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_phone_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    placeholder = { Text("Ej. Carlos Ruiz") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = TextSecondary)
                    },
                    colors = radioTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text("Indicativo / Alias (opcional)") },
                    placeholder = { Text("Ej. Alfa-2") },
                    singleLine = true,
                    colors = radioTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Abrir canal privado al guardar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = openNow,
                        onCheckedChange = { openNow = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = RadioEmerald
                        )
                    )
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
                        onClick = {
                            onSave(name, phone, alias, openNow)
                            onDismiss()
                        },
                        enabled = phone.trim().length >= 6,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalAmber,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("contact_save_button")
                    ) {
                        Text("Guardar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun PinUnlockDialog(
    channel: ChannelEntity,
    errorText: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, PrivateCyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PrivateCyanDim)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = PrivateCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Canal privado",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${channel.code} • ${channel.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrivateCyan
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinInput = it },
                    label = { Text("Ingresa el PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorText != null,
                    supportingText = errorText?.let { msg -> { Text(msg, color = DangerCoral) } },
                    colors = radioTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_unlock_input")
                )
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
                        onClick = { onConfirm(pinInput) },
                        enabled = pinInput.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrivateCyan,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("pin_unlock_confirm")
                    ) {
                        Text("Desbloquear", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSettingsDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSaveIdentity: (String, String) -> Unit,
    onToggleHoldMode: (Boolean) -> Unit,
    onToggleRogerBeep: (Boolean) -> Unit
) {
    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var phone by remember(profile.phoneNumber) { mutableStateOf(profile.phoneNumber) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = "Mi radio y ajustes",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tu nombre o indicativo") },
                    singleLine = true,
                    colors = radioTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Tu número de teléfono") },
                    placeholder = { Text("+52 55 0000 0000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = radioTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PanelElevated,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mantener para hablar", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    text = if (profile.holdToTalk) "Activo: presiona sin soltar" else "Inactivo: toca para iniciar/detener",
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
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tono de radio (Roger Beep)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    text = "Sonido corto al abrir y cerrar transmisión",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = profile.rogerBeepEnabled,
                                onCheckedChange = onToggleRogerBeep,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBg,
                                    checkedTrackColor = RadioEmerald
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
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
                            onSaveIdentity(name, phone)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalAmber,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("profile_save_button")
                    ) {
                        Text("Guardar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ImageLightboxDialog(
    imagePath: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg.copy(alpha = 0.96f))
                .clickable(onClick = onDismiss)
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = "Vista previa de imagen",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 40.dp, end = 16.dp)
                    .clip(CircleShape)
                    .background(PanelHighest)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cerrar imagen",
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
fun ContactNotFoundInviteDialog(
    displayName: String,
    phoneNumber: String,
    myUsername: String,
    canSaveAnyway: Boolean,
    onSendInvite: () -> Unit,
    onSaveAnyway: () -> Unit,
    onDismiss: () -> Unit
) {
    val label = displayName.trim().ifEmpty { phoneNumber }
    val handleText = myUsername.trim().takeIf { it.isNotEmpty() }?.let { "@$it" } ?: "tu usuario"
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("contact_invite_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(SignalAmber.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        tint = SignalAmber,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Número no encontrado",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "El número $phoneNumber ($label) no se encuentra registrado en FenixTalk o el usuario se registró sin número de teléfono.\n\nEnvíale una invitación para que descargue la app y te contacte con tu usuario ($handleText).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onSendInvite,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalAmber,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("send_invite_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enviar invitación", fontWeight = FontWeight.Bold)
                }
                if (canSaveAnyway) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onSaveAnyway,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_contact_anyway_button")
                    ) {
                        Text("Guardar contacto igual", color = TextPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dismiss_invite_dialog_button")
                ) {
                    Text("Cerrar", color = TextSecondary)
                }
            }
        }
    }
}
