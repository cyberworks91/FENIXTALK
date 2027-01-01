package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AdminChannelRecord
import com.example.data.remote.AdminOverview
import com.example.data.remote.AdminUserRecord
import com.example.data.remote.ServerToneItem
import com.example.data.repository.RadioRepository
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PrivateCyan
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.util.Locale

@Composable
internal fun panelFieldColors() = OutlinedTextFieldDefaults.colors(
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

@Composable
internal fun AdminGeneralOverviewCards(
    overview: AdminOverview?,
    serverTones: List<ServerToneItem>,
    isLoading: Boolean,
    isTempLocalMode: Boolean,
    onRefreshOverview: () -> Unit,
    onUploadToneClick: (toneName: String) -> Unit,
    onDeleteTone: (ServerToneItem) -> Unit
) {
    var toneNameDraft by remember { mutableStateOf("") }

    // Storage & DB Card
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AnodizedSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.CloudQueue,
                    contentDescription = null,
                    tint = SignalAmber,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Almacén en la nube y base de datos",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefreshOverview,
                    enabled = !isLoading && !isTempLocalMode,
                    modifier = Modifier.testTag("admin_overview_refresh")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar estado", tint = SignalAmber)
                }
            }

            if (isTempLocalMode) {
                Text(
                    text = "Registra primero un administrador en el servidor para ver el almacenamiento en la nube, el estado de la base de datos y administrar tonos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else if (overview == null) {
                Text(
                    text = "Pulsa actualizar para consultar las métricas de Cloudflare D1.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary
                )
            } else {
                val ratio = (overview.usedBytes.toFloat() / overview.quotaBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                val usedLabel = RadioRepository.formatFileSize(overview.usedBytes)
                val quotaLabel = String.format(Locale.US, "%.1f GB", overview.quotaBytes / (1024.0 * 1024.0 * 1024.0))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = RadioEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Base de datos: ${overview.dbStatus.uppercase(Locale.US)} (v${overview.schemaVersion})",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = RadioEmerald
                        )
                    }
                    Text(
                        text = overview.mediaStorage.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SignalAmber
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Espacio usado", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            "$usedLabel / $quotaLabel",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ratio.coerceAtLeast(0.01f) },
                        color = SignalAmber,
                        trackColor = PanelElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = "Multimedia efímera: ${RadioRepository.formatFileSize(overview.mediaBytes)} (${overview.mediaCount} arch.) • Tonos: ${RadioRepository.formatFileSize(overview.toneBytes)} (${overview.toneCount})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricPill("Usuarios", "${overview.usersCount}", "${overview.blockedUsersCount} bloq.", Modifier.weight(1f))
                    MetricPill("Canales", "${overview.channelsCount}", "${overview.blockedChannelsCount} bloq.", Modifier.weight(1f))
                    MetricPill("Pendientes", "${overview.pendingMessagesCount}", "Packs: ${overview.stickerPacksCount}", Modifier.weight(1f))
                }
            }
        }
    }

    // Server Tones Management Card
    if (!isTempLocalMode) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = SignalAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tonos en el servidor",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
                Text(
                    text = "Sube archivos de audio (máx. 3 MB) para que todos los usuarios los vean y descarguen desde Configuración.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = toneNameDraft,
                    onValueChange = { toneNameDraft = it },
                    label = { Text("Nombre del nuevo tono") },
                    placeholder = { Text("ej: Alerta Fenix HD") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = panelFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_tone_name_input")
                )
                Button(
                    onClick = {
                        val name = toneNameDraft.trim()
                        onUploadToneClick(name)
                        toneNameDraft = ""
                    },
                    enabled = !isLoading && toneNameDraft.trim().isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalAmber,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_upload_tone_button")
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Elegir audio y subir tono", fontWeight = FontWeight.Bold)
                }

                if (serverTones.isEmpty()) {
                    Text(
                        text = "Aún no hay tonos subidos en el servidor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary
                    )
                } else {
                    serverTones.forEachIndexed { idx, tone ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = RadioEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tone.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${tone.fileName} • ${RadioRepository.formatFileSize(tone.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteTone(tone) },
                                modifier = Modifier.testTag("admin_delete_tone_${tone.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar tono",
                                    tint = DangerCoral
                                )
                            }
                        }
                        if (idx < serverTones.lastIndex) {
                            HorizontalDivider(color = HairlineBorder)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PanelElevated,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
        }
    }
}

@Composable
internal fun AdminUsersTabContent(
    users: List<AdminUserRecord>,
    currentAdminUsername: String,
    isLoading: Boolean,
    isTempLocalMode: Boolean,
    onRefresh: () -> Unit,
    onCreateUser: (username: String, password: String, displayName: String, phone: String, desc: String, isAdmin: Boolean) -> Unit,
    onEditUser: (username: String, displayName: String, phone: String, desc: String, newPassword: String, isAdmin: Boolean) -> Unit,
    onToggleBlock: (AdminUserRecord) -> Unit,
    onDeleteUser: (AdminUserRecord) -> Unit
) {
    if (isTempLocalMode) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Primero registra un administrador real en la pestaña General para gestionar los usuarios del servidor.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    var search by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<AdminUserRecord?>(null) }
    var deletingUser by remember { mutableStateOf<AdminUserRecord?>(null) }

    val filtered = remember(users, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter {
            it.username.contains(q, true) ||
                it.displayName.contains(q, true) ||
                it.phoneRaw.contains(q, true)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = ObsidianBg),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("admin_create_user_button")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Crear usuario", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onRefresh,
                enabled = !isLoading,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar usuarios", tint = SignalAmber)
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Buscar por usuario, nombre o teléfono…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextTertiary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = panelFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_users_search")
        )

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AnodizedSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No se encontraron usuarios.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.forEach { user ->
                val isSelf = user.username.equals(currentAdminUsername, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(
                        1.dp,
                        when {
                            user.isBlocked -> DangerCoral.copy(alpha = 0.5f)
                            user.isAppAdmin -> SignalAmber.copy(alpha = 0.45f)
                            else -> HairlineBorder
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = PanelElevated,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = when {
                                            user.isBlocked -> Icons.Rounded.Block
                                            user.isAppAdmin -> Icons.Rounded.Shield
                                            else -> Icons.Rounded.CheckCircle
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            user.isBlocked -> DangerCoral
                                            user.isAppAdmin -> SignalAmber
                                            else -> RadioEmerald
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = user.displayName.ifBlank { user.username },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (user.isAppAdmin) {
                                        MiniTag("ADMIN", SignalAmber)
                                    }
                                    if (user.isBlocked) {
                                        MiniTag("BLOQUEADO", DangerCoral)
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append("@${user.username}")
                                        if (user.phoneRaw.isNotBlank()) append(" • ${user.phoneRaw}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { editingUser = user },
                                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_edit_user_${user.username}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Editar", color = SignalAmber, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onToggleBlock(user) },
                                enabled = !isSelf,
                                border = BorderStroke(
                                    1.dp,
                                    (if (user.isBlocked) RadioEmerald else DangerCoral).copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_block_user_${user.username}")
                            ) {
                                Text(
                                    text = if (user.isBlocked) "Desbloq." else "Bloquear",
                                    color = if (user.isBlocked) RadioEmerald else DangerCoral,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = { deletingUser = user },
                                enabled = !isSelf,
                                modifier = Modifier.testTag("admin_delete_user_${user.username}")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar usuario",
                                    tint = if (isSelf) TextTertiary else DangerCoral
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        UserFormDialog(
            title = "Crear nuevo usuario",
            initialUser = null,
            onDismiss = { showCreateDialog = false },
            onConfirm = { username, password, displayName, phone, desc, isAdmin ->
                onCreateUser(username, password, displayName, phone, desc, isAdmin)
                showCreateDialog = false
            }
        )
    }

    editingUser?.let { target ->
        UserFormDialog(
            title = "Editar @${target.username}",
            initialUser = target,
            onDismiss = { editingUser = null },
            onConfirm = { _, password, displayName, phone, desc, isAdmin ->
                onEditUser(target.username, displayName, phone, desc, password, isAdmin)
                editingUser = null
            }
        )
    }

    deletingUser?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingUser = null },
            containerColor = AnodizedSurface,
            title = { Text("Eliminar usuario", color = TextPrimary) },
            text = { Text("¿Seguro que deseas eliminar permanentemente a @${target.username}?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUser(target)
                        deletingUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCoral, contentColor = Color.White)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingUser = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun UserFormDialog(
    title: String,
    initialUser: AdminUserRecord?,
    onDismiss: () -> Unit,
    onConfirm: (username: String, password: String, displayName: String, phone: String, desc: String, isAdmin: Boolean) -> Unit
) {
    val isEdit = initialUser != null
    var username by remember { mutableStateOf(initialUser?.username.orEmpty()) }
    var displayName by remember { mutableStateOf(initialUser?.displayName.orEmpty()) }
    var phone by remember { mutableStateOf(initialUser?.phoneRaw.orEmpty()) }
    var desc by remember { mutableStateOf(initialUser?.description.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var isAdmin by remember { mutableStateOf(initialUser?.isAppAdmin ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AnodizedSurface,
        title = { Text(title, color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isEdit) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Usuario *") },
                        singleLine = true,
                        colors = panelFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Nombre visible") },
                    singleLine = true,
                    colors = panelFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono (opcional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = panelFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Descripción") },
                    singleLine = true,
                    colors = panelFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (isEdit) "Nueva contraseña (opcional)" else "Contraseña *") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    colors = panelFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Rol administrador", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(
                        checked = isAdmin,
                        onCheckedChange = { isAdmin = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = SignalAmber, checkedThumbColor = ObsidianBg)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(username, password, displayName, phone, desc, isAdmin) },
                enabled = (isEdit || username.trim().length >= 3) && (isEdit || password.length >= 6),
                colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = ObsidianBg)
            ) {
                Text(if (isEdit) "Guardar" else "Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = TextSecondary) }
        }
    )
}

@Composable
internal fun AdminChannelsTabContent(
    channels: List<AdminChannelRecord>,
    isLoading: Boolean,
    isTempLocalMode: Boolean,
    onRefresh: () -> Unit,
    onTogglePrivate: (AdminChannelRecord) -> Unit,
    onToggleBlock: (AdminChannelRecord) -> Unit,
    onChangeChannelPin: (AdminChannelRecord, String) -> Unit,
    onDeleteChannel: (AdminChannelRecord) -> Unit
) {
    if (isTempLocalMode) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AnodizedSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Primero registra un administrador real en la pestaña General para gestionar los canales del servidor.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    var search by remember { mutableStateOf("") }
    var pinTarget by remember { mutableStateOf<AdminChannelRecord?>(null) }
    var deleteTarget by remember { mutableStateOf<AdminChannelRecord?>(null) }

    val filtered = remember(channels, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) channels
        else channels.filter {
            it.name.contains(q, true) || it.code.contains(q, true)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Buscar canal o código…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = panelFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_channels_search")
            )
            OutlinedButton(
                onClick = onRefresh,
                enabled = !isLoading,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.height(52.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar canales", tint = SignalAmber)
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AnodizedSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No hay canales registrados en el servidor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.forEach { ch ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(
                        1.dp,
                        when {
                            ch.isBlocked -> DangerCoral.copy(alpha = 0.5f)
                            ch.isPrivate -> PrivateCyan.copy(alpha = 0.45f)
                            else -> HairlineBorder
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (ch.isPrivate) Icons.Rounded.Lock else Icons.Rounded.Public,
                                contentDescription = null,
                                tint = if (ch.isPrivate) PrivateCyan else RadioEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    MiniTag(if (ch.isPrivate) "PRIVADO" else "PÚBLICO", if (ch.isPrivate) PrivateCyan else RadioEmerald)
                                    if (ch.isBlocked) MiniTag("BLOQUEADO", DangerCoral)
                                }
                                Text(
                                    text = "${ch.code} • ${ch.memberCount} miembros" + if (ch.isPrivate && ch.hasPin) " • Con clave" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onTogglePrivate(ch) },
                                border = BorderStroke(1.dp, PrivateCyan.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_toggle_private_${ch.id}")
                            ) {
                                Icon(
                                    if (ch.isPrivate) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = PrivateCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (ch.isPrivate) "Público" else "Privado",
                                    color = PrivateCyan,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = { onToggleBlock(ch) },
                                border = BorderStroke(
                                    1.dp,
                                    (if (ch.isBlocked) RadioEmerald else DangerCoral).copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_block_channel_${ch.id}")
                            ) {
                                Text(
                                    text = if (ch.isBlocked) "Desbloq." else "Bloquear",
                                    color = if (ch.isBlocked) RadioEmerald else DangerCoral,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (ch.isPrivate) {
                                OutlinedButton(
                                    onClick = { pinTarget = ch },
                                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_pin_channel_${ch.id}")
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cambiar contraseña", color = SignalAmber, maxLines = 1)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            IconButton(
                                onClick = { deleteTarget = ch },
                                modifier = Modifier.testTag("admin_delete_channel_${ch.id}")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar canal", tint = DangerCoral)
                            }
                        }
                    }
                }
            }
        }
    }

    pinTarget?.let { target ->
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pinTarget = null },
            containerColor = AnodizedSurface,
            title = { Text("Contraseña de ${target.name}", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Ingresa la nueva contraseña/PIN (4 a 64 caracteres). Déjala vacía para quitar la clave.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it },
                        label = { Text("Nueva contraseña / PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = panelFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onChangeChannelPin(target, newPin.trim())
                        pinTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = ObsidianBg)
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pinTarget = null }) { Text("Cancelar", color = TextSecondary) }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = AnodizedSurface,
            title = { Text("Eliminar canal", color = TextPrimary) },
            text = { Text("¿Seguro que deseas eliminar permanentemente el canal \"${target.name}\"?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteChannel(target)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCoral, contentColor = Color.White)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancelar", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun MiniTag(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
