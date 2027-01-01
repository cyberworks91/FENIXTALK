package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.MessageEntity
import com.example.data.local.MessageType
import com.example.data.repository.RadioRepository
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
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageActionsSheet(
    message: MessageEntity,
    onDismiss: () -> Unit,
    onEditClick: (MessageEntity) -> Unit,
    onDeleteClick: (MessageEntity) -> Unit,
    onCopyTextClick: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var remainingSeconds by remember(message.id) {
        mutableLongStateOf(RadioRepository.remainingModifySeconds(message))
    }

    // Live countdown tick so options lock accurately right when 3 minutes expire
    LaunchedEffect(message.id) {
        while (remainingSeconds > 0L) {
            delay(1000L)
            remainingSeconds = RadioRepository.remainingModifySeconds(message)
        }
    }

    val canModify = message.isOutgoing && remainingSeconds > 0L
    val canEditText = canModify && message.messageType == MessageType.TEXT
    val canCopy = message.textContent.isNotBlank() && message.messageType == MessageType.TEXT

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AnodizedSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Opciones del mensaje",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Preview quote
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PanelElevated,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when (message.messageType) {
                        MessageType.TEXT -> message.textContent
                        MessageType.VOICE -> "Audio guardado (${RadioRepository.formatDurationSeconds((message.audioDurationMs / 1000L).coerceAtLeast(1L))})"
                        MessageType.IMAGE -> message.attachmentName ?: "Imagen adjunta"
                        MessageType.FILE -> message.attachmentName ?: "Archivo adjunto"
                        MessageType.SYSTEM -> message.textContent
                        MessageType.TOQUE -> if (message.isOutgoing) "Le diste un toque" else "Te dio un toque"
                        MessageType.STICKER -> "Sticker"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3-minute window status indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = if (canModify) SignalAmber else TextTertiary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (canModify) {
                        "Puedes editar o borrar durante ${RadioRepository.formatDurationSeconds(remainingSeconds)} más."
                    } else if (!message.isOutgoing) {
                        "Solo puedes editar o borrar tus propios mensajes."
                    } else {
                        "Pasaron más de 3 minutos. Ya no se puede editar ni borrar."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (canModify) SignalAmber else TextTertiary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (canCopy) {
                ActionSheetRow(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Copiar texto",
                    accent = RadioEmerald,
                    testTag = "action_copy_message",
                    onClick = {
                        onDismiss()
                        onCopyTextClick(message.textContent)
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (canEditText) {
                ActionSheetRow(
                    icon = Icons.Rounded.Edit,
                    label = "Editar mensaje",
                    accent = SignalAmber,
                    testTag = "action_edit_message",
                    onClick = {
                        onDismiss()
                        onEditClick(message)
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (canModify) {
                ActionSheetRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Borrar mensaje",
                    accent = DangerCoral,
                    testTag = "action_delete_message",
                    onClick = {
                        onDismiss()
                        onDeleteClick(message)
                    }
                )
            }
        }
    }
}

@Composable
private fun ActionSheetRow(
    icon: ImageVector,
    label: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PanelElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (accent == DangerCoral) DangerCoral else TextPrimary
            )
        }
    }
}

@Composable
fun EditMessageDialog(
    message: MessageEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var draft by remember(message.id) { mutableStateOf(message.textContent) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Editar mensaje",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Solo disponible durante los primeros 3 minutos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SignalAmber,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = SignalAmber,
                        focusedContainerColor = PanelElevated,
                        unfocusedContainerColor = PanelElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_message_input")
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
                        onClick = {
                            if (draft.isNotBlank()) {
                                onConfirm(draft)
                                onDismiss()
                            }
                        },
                        enabled = draft.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalAmber,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("edit_message_save")
                    ) {
                        Text("Guardar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
